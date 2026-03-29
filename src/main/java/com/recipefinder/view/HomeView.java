package com.recipefinder.view;

import com.recipefinder.model.Recipe;
import com.recipefinder.service.GeminiService;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.concurrent.Task;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Trang chủ — tương đương HomePage.jsx + ImageUploadComponent.jsx +
 * IdentifiedIngredientsList.jsx + RecipeSuggestionsList.jsx + RecipeCard.jsx.
 *
 * Cho phép chọn ảnh nguyên liệu → AI nhận diện → hiển thị kết quả.
 */
public class HomeView {

    private final GeminiService geminiService;
    private final Consumer<String> onViewRecipe;
    private File selectedFile;
    private ImageView previewImage;
    private VBox resultsContainer;
    private Button identifyButton;
    private Label statusLabel;
    private ProgressIndicator progressIndicator;

    public HomeView(GeminiService geminiService, Consumer<String> onViewRecipe) {
        this.geminiService = geminiService;
        this.onViewRecipe = onViewRecipe;
    }

    public ScrollPane createView(Stage stage) {
        VBox root = new VBox(24);
        root.setPadding(new Insets(32, 40, 40, 40));
        root.setAlignment(Pos.TOP_CENTER);
        root.setStyle("-fx-background-color: #F7F9FC;");

        // ========== Header Section ==========
        VBox headerSection = new VBox(8);
        headerSection.setAlignment(Pos.CENTER);

        Label title = new Label("What's in your fridge?");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");

        Label subtitle = new Label("Upload a photo of your ingredients and we'll suggest recipes for you.");
        subtitle.setStyle("-fx-font-size: 15px; -fx-text-fill: #636E72;");

        headerSection.getChildren().addAll(title, subtitle);

        // ========== Upload Card ==========
        VBox uploadCard = new VBox(16);
        uploadCard.setAlignment(Pos.CENTER);
        uploadCard.setMaxWidth(560);
        uploadCard.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 16px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);
            -fx-padding: 24px;
        """);

        // Upload zone
        VBox uploadZone = new VBox(12);
        uploadZone.setAlignment(Pos.CENTER);
        uploadZone.setPrefHeight(240);
        uploadZone.setStyle("""
            -fx-border-color: #DFE6E9;
            -fx-border-width: 2px;
            -fx-border-style: dashed;
            -fx-border-radius: 12px;
            -fx-background-color: #FAFBFC;
            -fx-background-radius: 12px;
            -fx-cursor: hand;
        """);

        previewImage = new ImageView();
        previewImage.setFitWidth(520);
        previewImage.setFitHeight(280);
        previewImage.setPreserveRatio(true);
        previewImage.setSmooth(true);
        previewImage.setVisible(false);
        previewImage.setManaged(false);

        Label uploadIcon = new Label("📷");
        uploadIcon.setStyle("-fx-font-size: 48px;");

        Label uploadTitle = new Label("Click to browse files");
        uploadTitle.setStyle("-fx-font-size: 17px; -fx-font-weight: 600; -fx-text-fill: #2D3436;");

        Label uploadHint = new Label("Supports JPG, PNG, WEBP (max 5MB)");
        uploadHint.setStyle("-fx-font-size: 13px; -fx-text-fill: #636E72;");

        VBox uploadPlaceholder = new VBox(8, uploadIcon, uploadTitle, uploadHint);
        uploadPlaceholder.setAlignment(Pos.CENTER);

        uploadZone.getChildren().addAll(uploadPlaceholder, previewImage);

        uploadZone.setOnMouseClicked(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Select Food Image");
            fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.webp")
            );
            File file = fileChooser.showOpenDialog(stage);
            if (file != null) {
                if (file.length() > 5 * 1024 * 1024) {
                    showAlert("File is too large. Please select an image under 5MB.");
                    return;
                }
                selectedFile = file;
                try {
                    Image img = new Image(new FileInputStream(file));
                    previewImage.setImage(img);
                    previewImage.setVisible(true);
                    previewImage.setManaged(true);
                    uploadPlaceholder.setVisible(false);
                    uploadPlaceholder.setManaged(false);
                    identifyButton.setDisable(false);
                } catch (Exception ex) {
                    showAlert("Failed to load image: " + ex.getMessage());
                }
            }
        });

        // Identify button
        identifyButton = new Button("🔍  Identify Ingredients");
        identifyButton.setDisable(true);
        identifyButton.setMaxWidth(300);
        identifyButton.setPrefHeight(44);
        identifyButton.setStyle("""
            -fx-background-color: #FF6B6B;
            -fx-text-fill: white;
            -fx-font-size: 15px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-cursor: hand;
        """);
        identifyButton.setOnMouseEntered(e -> identifyButton.setStyle("""
            -fx-background-color: #ff5252;
            -fx-text-fill: white;
            -fx-font-size: 15px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-cursor: hand;
        """));
        identifyButton.setOnMouseExited(e -> identifyButton.setStyle("""
            -fx-background-color: #FF6B6B;
            -fx-text-fill: white;
            -fx-font-size: 15px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-cursor: hand;
        """));

        uploadCard.getChildren().addAll(uploadZone, identifyButton);

        // ========== Loading indicator ==========
        HBox loadingBox = new HBox(12);
        loadingBox.setAlignment(Pos.CENTER);
        loadingBox.setVisible(false);
        loadingBox.setManaged(false);

        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(32, 32);

        statusLabel = new Label("Identifying ingredients and searching recipes...");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #636E72;");

        loadingBox.getChildren().addAll(progressIndicator, statusLabel);

        // ========== Results ==========
        resultsContainer = new VBox(24);
        resultsContainer.setAlignment(Pos.TOP_CENTER);
        resultsContainer.setMaxWidth(800);

        // ========== Action ==========
        identifyButton.setOnAction(e -> {
            if (selectedFile == null) return;

            identifyButton.setDisable(true);
            loadingBox.setVisible(true);
            loadingBox.setManaged(true);
            resultsContainer.getChildren().clear();

            Task<Map<String, Object>> task = new Task<>() {
                @Override
                protected Map<String, Object> call() throws Exception {
                    return geminiService.identifyIngredients(selectedFile);
                }
            };

            task.setOnSucceeded(ev -> {
                loadingBox.setVisible(false);
                loadingBox.setManaged(false);
                identifyButton.setDisable(false);

                Map<String, Object> result = task.getValue();
                @SuppressWarnings("unchecked")
                List<String> ingredients = (List<String>) result.get("identifiedIngredients");
                @SuppressWarnings("unchecked")
                List<Recipe> recipes = (List<Recipe>) result.get("suggestedRecipes");

                if (ingredients.isEmpty()) {
                    showError("No clear ingredients found, please try another image.");
                    return;
                }

                // Show ingredients
                resultsContainer.getChildren().add(createIngredientsSection(ingredients));

                // Show recipes
                if (recipes != null && !recipes.isEmpty()) {
                    resultsContainer.getChildren().add(createRecipeSuggestionsSection(recipes));
                } else {
                    Label noRecipes = new Label("No recipes found with these ingredients.");
                    noRecipes.setStyle("-fx-font-size: 16px; -fx-text-fill: #636E72; -fx-padding: 24px;");
                    resultsContainer.getChildren().add(noRecipes);
                }
            });

            task.setOnFailed(ev -> {
                loadingBox.setVisible(false);
                loadingBox.setManaged(false);
                identifyButton.setDisable(false);
                Throwable ex = task.getException();
                showError("An error occurred: " + (ex != null ? ex.getMessage() : "Unknown error"));
            });

            new Thread(task).start();
        });

        root.getChildren().addAll(headerSection, uploadCard, loadingBox, resultsContainer);

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #F7F9FC;");
        return scrollPane;
    }

    // ==================== Identified Ingredients Section ====================
    // Tương đương IdentifiedIngredientsList.jsx

    private VBox createIngredientsSection(List<String> ingredients) {
        VBox section = new VBox(12);
        section.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 16px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.06), 8, 0, 0, 2);
            -fx-padding: 24px;
        """);
        section.setMaxWidth(600);

        Label title = new Label("✅  Identified Ingredients");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");

        FlowPane tagsPane = new FlowPane(8, 8);
        tagsPane.setAlignment(Pos.CENTER_LEFT);
        for (String ing : ingredients) {
            Label tag = new Label("✓ " + ing);
            tag.setStyle("""
                -fx-background-color: rgba(78, 205, 196, 0.12);
                -fx-text-fill: #2b8a83;
                -fx-padding: 6px 14px;
                -fx-background-radius: 20px;
                -fx-font-size: 14px;
                -fx-font-weight: 500;
            """);
            tagsPane.getChildren().add(tag);
        }

        section.getChildren().addAll(title, tagsPane);
        return section;
    }

    // ==================== Recipe Suggestions Section ====================
    // Tương đương RecipeSuggestionsList.jsx + RecipeCard.jsx

    private VBox createRecipeSuggestionsSection(List<Recipe> recipes) {
        VBox section = new VBox(12);
        section.setMaxWidth(800);

        Label title = new Label("🍽  Suggested Recipes");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");

        Label subtitle = new Label("Based on the ingredients we found, here's what you can make:");
        subtitle.setStyle("-fx-font-size: 14px; -fx-text-fill: #636E72;");

        FlowPane cardsFlow = new FlowPane(16, 16);
        cardsFlow.setAlignment(Pos.CENTER);

        for (Recipe recipe : recipes) {
            VBox card = createRecipeCard(recipe);
            cardsFlow.getChildren().add(card);
        }

        section.getChildren().addAll(title, subtitle, cardsFlow);
        return section;
    }

    private VBox createRecipeCard(Recipe recipe) {
        VBox card = new VBox(0);
        card.setPrefWidth(280);
        card.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 4);
            -fx-cursor: hand;
        """);

        // Recipe image
        ImageView recipeImg = new ImageView();
        recipeImg.setFitWidth(280);
        recipeImg.setFitHeight(180);
        recipeImg.setPreserveRatio(false);
        recipeImg.setSmooth(true);

        try {
            String imageUrl = recipe.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (imageUrl.startsWith("http")) {
                    recipeImg.setImage(new Image(imageUrl, 280, 180, false, true, true));
                } else {
                    recipeImg.setImage(new Image(new FileInputStream(imageUrl)));
                }
            }
        } catch (Exception e) {
            // Fallback placeholder
        }

        // Clip for rounded top
        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(280, 180);
        clip.setArcWidth(24); clip.setArcHeight(24);
        recipeImg.setClip(clip);

        // Card content
        VBox cardContent = new VBox(8);
        cardContent.setPadding(new Insets(14, 16, 16, 16));

        Label nameLabel = new Label(recipe.getName());
        nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #2D3436;");
        nameLabel.setWrapText(true);

        cardContent.getChildren().add(nameLabel);

        if (recipe.getMatchCount() > 0) {
            Label badge = new Label(recipe.getMatchCount() + " ingredient" + (recipe.getMatchCount() > 1 ? "s" : "") + " matched");
            badge.setStyle("""
                -fx-background-color: #FF6B6B;
                -fx-text-fill: white;
                -fx-padding: 3px 10px;
                -fx-background-radius: 12px;
                -fx-font-size: 12px;
                -fx-font-weight: 600;
            """);
            cardContent.getChildren().add(badge);
        }

        card.getChildren().addAll(recipeImg, cardContent);

        // Hover effect
        card.setOnMouseEntered(e -> card.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 16, 0, 0, 6);
            -fx-cursor: hand;
        """));
        card.setOnMouseExited(e -> card.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 4);
            -fx-cursor: hand;
        """));

        // Click → navigate to detail
        card.setOnMouseClicked(e -> onViewRecipe.accept(recipe.getId()));

        return card;
    }

    // ==================== Helpers ====================

    private void showError(String message) {
        VBox errorBox = new VBox();
        errorBox.setAlignment(Pos.CENTER);
        errorBox.setMaxWidth(600);
        errorBox.setStyle("""
            -fx-background-color: #ffeaa7;
            -fx-background-radius: 8px;
            -fx-padding: 16px;
        """);
        Label label = new Label("⚠ Error: " + message);
        label.setStyle("-fx-font-size: 14px; -fx-text-fill: #d63031; -fx-font-weight: 500;");
        label.setWrapText(true);
        errorBox.getChildren().add(label);
        resultsContainer.getChildren().add(0, errorBox);
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
