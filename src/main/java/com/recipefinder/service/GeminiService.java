package com.recipefinder.service;

import com.google.gson.*;
import com.recipefinder.db.DatabaseManager;
import com.recipefinder.model.Recipe;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;

/**
 * Dịch vụ gọi Gemini AI API — tương đương phần AI trong routes.js (React).
 * Sử dụng java.net.http.HttpClient thay cho Google GenAI Node SDK.
 */
public class GeminiService {

    private static final String GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta";
    private static final String GEMINI_MODEL = "gemini-2.5-flash";
    private static final String IMAGEN_MODEL = "imagen-4.0-fast-generate-001";

    private final String apiKey;
    private final HttpClient httpClient;
    private final Gson gson;

    public GeminiService(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newHttpClient();
        this.gson = new Gson();
    }

    // ==================== Identify Ingredients from Image ====================

    /**
     * Gửi ảnh tới Gemini để nhận diện nguyên liệu + gợi ý công thức.
     * Tương đương: POST /api/upload-image trong routes.js.
     *
     * @return Map chứa "identifiedIngredients" (List<String>) và "suggestedRecipes" (List<Recipe>)
     */
    public Map<String, Object> identifyIngredients(File imageFile) throws Exception {
        // Đọc ảnh và chuyển sang base64
        byte[] imageBytes = Files.readAllBytes(imageFile.toPath());
        String base64Data = Base64.getEncoder().encodeToString(imageBytes);
        String mimeType = getMimeType(imageFile.getName());

        // Tạo prompt (giống hệt React version)
        String prompt = """
            You are a chef AI. Identify raw food ingredients in this image.
            If no food found, return exactly: {"identifiedIngredients": [], "suggestedRecipes": []}
            Otherwise, suggest 2 concise recipes.
            Return ONLY valid JSON (no markdown).
            {
              "identifiedIngredients": ["ingredient1"],
              "suggestedRecipes": [
                {
                  "name": "Recipe Name",
                  "description": "Short description.",
                  "match_count": 1,
                  "ingredients": [
                    {"name": "ingredient1", "quantity": "1", "unit": "pcs"}
                  ],
                  "instructions": ["Step 1"]
                }
              ]
            }
            IMPORTANT: Keep instructions incredibly brief (max 2 steps). Limit output size.""";

        // Build request body
        JsonObject requestBody = new JsonObject();

        // contents
        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        content.addProperty("role", "user");

        JsonArray parts = new JsonArray();
        // Text part
        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", prompt);
        parts.add(textPart);
        // Image part
        JsonObject imagePart = new JsonObject();
        JsonObject inlineData = new JsonObject();
        inlineData.addProperty("mimeType", mimeType);
        inlineData.addProperty("data", base64Data);
        imagePart.add("inlineData", inlineData);
        parts.add(imagePart);

        content.add("parts", parts);
        contents.add(content);
        requestBody.add("contents", contents);

        // generationConfig
        JsonObject config = new JsonObject();
        config.addProperty("responseMimeType", "application/json");
        config.addProperty("maxOutputTokens", 8192);
        requestBody.add("generationConfig", config);

        // Gửi request
        String url = GEMINI_API_BASE + "/models/" + GEMINI_MODEL + ":generateContent?key=" + apiKey;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Gemini API error: " + response.statusCode() + " - " + response.body());
        }

        // Parse response
        JsonObject responseJson = JsonParser.parseString(response.body()).getAsJsonObject();
        String textResponse = responseJson
                .getAsJsonArray("candidates").get(0).getAsJsonObject()
                .getAsJsonObject("content")
                .getAsJsonArray("parts").get(0).getAsJsonObject()
                .get("text").getAsString().trim();

        JsonObject aiData;
        try {
            aiData = JsonParser.parseString(textResponse).getAsJsonObject();
        } catch (Exception e) {
            System.err.println("Gemini output could not be parsed: " + textResponse);
            aiData = new JsonObject();
            aiData.add("identifiedIngredients", new JsonArray());
            aiData.add("suggestedRecipes", new JsonArray());
        }

        // Extract ingredients
        List<String> identifiedIngredients = new ArrayList<>();
        JsonArray ingArray = aiData.getAsJsonArray("identifiedIngredients");
        if (ingArray != null) {
            for (JsonElement el : ingArray) {
                identifiedIngredients.add(el.getAsString());
            }
        }

        // Extract & save recipes to DB
        List<Recipe> savedRecipes = new ArrayList<>();
        JsonArray recipesArray = aiData.getAsJsonArray("suggestedRecipes");
        DatabaseManager db = DatabaseManager.getInstance();

        if (recipesArray != null) {
            for (JsonElement el : recipesArray) {
                JsonObject r = el.getAsJsonObject();
                if (!r.has("name") || r.get("name").getAsString().isEmpty()) continue;

                String recipeId = "AI_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
                String name = r.get("name").getAsString();
                String description = r.has("description") ? r.get("description").getAsString() : "";

                // Instructions
                StringBuilder instructionsText = new StringBuilder();
                if (r.has("instructions") && r.get("instructions").isJsonArray()) {
                    JsonArray instrArr = r.getAsJsonArray("instructions");
                    for (int i = 0; i < instrArr.size(); i++) {
                        if (i > 0) instructionsText.append("\\n");
                        instructionsText.append(instrArr.get(i).getAsString());
                    }
                }

                // Generate image
                String imageUrl = "https://placehold.co/800x600?text=Recipe";
                try {
                    String generatedPath = generateRecipeImage(name);
                    if (generatedPath != null) {
                        imageUrl = generatedPath;
                    }
                } catch (Exception ex) {
                    System.err.println("Image generation failed for " + name + ": " + ex.getMessage());
                }

                // Save recipe to DB
                db.insertRecipeDirect(recipeId, name, description, instructionsText.toString(), imageUrl);

                // Save ingredients
                if (r.has("ingredients") && r.get("ingredients").isJsonArray()) {
                    for (JsonElement ingEl : r.getAsJsonArray("ingredients")) {
                        JsonObject ing = ingEl.getAsJsonObject();
                        if (!ing.has("name")) continue;
                        String ingId = db.insertOrGetIngredient(ing.get("name").getAsString());
                        String qty = ing.has("quantity") ? ing.get("quantity").getAsString() : "";
                        String unit = ing.has("unit") ? ing.get("unit").getAsString() : "";
                        db.mapRecipeIngredient(recipeId, ingId, qty, unit);
                    }
                }

                Recipe savedRecipe = new Recipe(recipeId, name, description, instructionsText.toString(), imageUrl);
                int matchCount = r.has("match_count") ? r.get("match_count").getAsInt() : identifiedIngredients.size();
                savedRecipe.setMatchCount(matchCount);
                savedRecipes.add(savedRecipe);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("identifiedIngredients", identifiedIngredients);
        result.put("suggestedRecipes", savedRecipes);
        return result;
    }

    // ==================== Generate Recipe Image ====================

    /**
     * Tạo ảnh AI cho recipe — tương đương POST /api/generate-image.
     * @return đường dẫn file local hoặc null
     */
    public String generateRecipeImage(String recipeName) throws Exception {
        String prompt = "Delicious food photography of a dish called: " + recipeName +
                ". High quality, appetizing, studio lighting, hyperrealistic.";

        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("model", "models/" + IMAGEN_MODEL);

        JsonArray instances = new JsonArray();
        JsonObject inst = new JsonObject();
        inst.addProperty("prompt", prompt);
        instances.add(inst);
        requestBody.add("instances", instances);

        JsonObject parameters = new JsonObject();
        parameters.addProperty("sampleCount", 1);
        requestBody.add("parameters", parameters);

        String url = GEMINI_API_BASE + "/models/" + IMAGEN_MODEL + ":predict?key=" + apiKey;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            System.err.println("Imagen API error: " + response.statusCode() + " - " + response.body());
            return null;
        }

        JsonObject responseJson = JsonParser.parseString(response.body()).getAsJsonObject();
        JsonArray predictions = responseJson.getAsJsonArray("predictions");
        if (predictions != null && predictions.size() > 0) {
            String base64Image = predictions.get(0).getAsJsonObject().get("bytesBase64Encoded").getAsString();
            byte[] imgBytes = Base64.getDecoder().decode(base64Image);

            // Lưu file ảnh
            File uploadsDir = new File("uploads");
            if (!uploadsDir.exists()) uploadsDir.mkdirs();

            String fileName = "recipe_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000) + ".jpg";
            File outputFile = new File(uploadsDir, fileName);
            Files.write(outputFile.toPath(), imgBytes);

            return outputFile.getAbsolutePath();
        }

        return null;
    }

    // ==================== Helpers ====================

    private String getMimeType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }
}
