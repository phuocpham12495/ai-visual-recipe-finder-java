package com.recipefinder.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Model công thức nấu ăn — tương ứng bảng "recipes" trong SQLite.
 */
public class Recipe {
    private String id;
    private String name;
    private String description;
    private String instructions;   // lưu dạng text, phân cách bởi "\\n"
    private String imageUrl;

    // populated khi load chi tiết
    private List<RecipeIngredient> ingredients = new ArrayList<>();
    // populated khi AI trả kết quả
    private int matchCount;

    public Recipe() {}

    public Recipe(String id, String name, String description, String instructions, String imageUrl) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.instructions = instructions;
        this.imageUrl = imageUrl;
    }

    // ---------- Getters & Setters ----------

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public List<RecipeIngredient> getIngredients() { return ingredients; }
    public void setIngredients(List<RecipeIngredient> ingredients) { this.ingredients = ingredients; }

    public int getMatchCount() { return matchCount; }
    public void setMatchCount(int matchCount) { this.matchCount = matchCount; }

    /**
     * Trả về instructions dạng List<String> (tách theo "\\n").
     */
    public List<String> getInstructionSteps() {
        if (instructions == null || instructions.isEmpty()) return List.of();
        return List.of(instructions.split("\\\\n"));
    }
}
