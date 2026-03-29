package com.recipefinder.view;

import com.recipefinder.db.DatabaseManager;
import com.recipefinder.model.Recipe;
import com.recipefinder.model.RecipeIngredient;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;

import java.io.FileInputStream;
import java.util.List;

/**
 * Trang chi tiết recipe — tương đương RecipeDetailPage.jsx + RecipeDetailsComponent.jsx.
 * Hiển thị ảnh, ingredients, instructions (numbered steps).
 */
public class RecipeDetailView {

    private final DatabaseManager db;
    private final Runnable onBack;

    public RecipeDetailView(DatabaseManager db, Runnable onBack) {
        this.db = db;
        this.onBack = onBack;
    }

    public ScrollPane createView(String recipeId) {
        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: #F7F9FC;");

        Recipe recipe = db.getRecipeById(recipeId);

        if (recipe == null) {
            root.setPadding(new Insets(32, 40, 40, 40));
            Button backBtn = createBackButton();
            Label errorLabel = new Label("⚠ Recipe not found.");
            errorLabel.setStyle("""
                -fx-background-color: #ffeaa7;
                -fx-text-fill: #d63031;
                -fx-padding: 16px;
                -fx-background-radius: 8px;
                -fx-font-size: 14px;
            """);
            root.getChildren().addAll(backBtn, errorLabel);
        } else {
            // Back button
            HBox topBar = new HBox();
            topBar.setPadding(new Insets(24, 40, 12, 40));
            topBar.getChildren().add(createBackButton());

            // Card
            VBox card = new VBox(0);
            card.setMaxWidth(900);
            card.setStyle("""
                -fx-background-color: white;
                -fx-background-radius: 16px;
                -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);
            """);

            // Hero image
            ImageView heroImg = new ImageView();
            heroImg.setFitWidth(900);
            heroImg.setFitHeight(350);
            heroImg.setPreserveRatio(false);
            heroImg.setSmooth(true);

            try {
                String imageUrl = recipe.getImageUrl();
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    if (imageUrl.startsWith("http")) {
                        heroImg.setImage(new Image(imageUrl, 900, 350, false, true, true));
                    } else {
                        heroImg.setImage(new Image(new FileInputStream(imageUrl)));
                    }
                }
            } catch (Exception e) { /* fallback */ }

            // Clip top corners
            javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(900, 350);
            clip.setArcWidth(32); clip.setArcHeight(32);
            heroImg.setClip(clip);

            // Content
            VBox content = new VBox(20);
            content.setPadding(new Insets(28, 32, 32, 32));

            // Title
            Label nameLabel = new Label(recipe.getName());
            nameLabel.setStyle("-fx-font-size: 30px; -fx-font-weight: 700; -fx-text-fill: #FF6B6B;");
            nameLabel.setWrapText(true);

            // Description
            Label descLabel = new Label(recipe.getDescription() != null ? recipe.getDescription() : "");
            descLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #636E72;");
            descLabel.setWrapText(true);

            // Meta badges (giống React: 30 mins, 2 servings, Easy)
            HBox metaRow = new HBox(24);
            metaRow.setPadding(new Insets(0, 0, 16, 0));
            metaRow.setStyle("-fx-border-color: transparent transparent #DFE6E9 transparent; -fx-border-width: 0 0 1 0;");

            metaRow.getChildren().addAll(
                createMetaBadge("⏱", "30 mins"),
                createMetaBadge("👥", "2 servings"),
                createMetaBadge("👨‍🍳", "Easy")
            );

            // Grid: Ingredients + Instructions
            HBox grid = new HBox(40);

            VBox ingredientsColumn = createIngredientsColumn(recipe.getIngredients());
            VBox instructionsColumn = createInstructionsColumn(recipe.getInstructionSteps());

            HBox.setHgrow(instructionsColumn, Priority.ALWAYS);

            grid.getChildren().addAll(ingredientsColumn, instructionsColumn);

            content.getChildren().addAll(nameLabel, descLabel, metaRow, grid);
            card.getChildren().addAll(heroImg, content);

            VBox outerWrap = new VBox(card);
            outerWrap.setAlignment(Pos.TOP_CENTER);
            outerWrap.setPadding(new Insets(0, 40, 40, 40));

            root.getChildren().addAll(topBar, outerWrap);
        }

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #F7F9FC;");
        return scrollPane;
    }

    private Button createBackButton() {
        Button backBtn = new Button("◀  Back");
        backBtn.setStyle("""
            -fx-background-color: transparent;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 20px;
            -fx-font-size: 14px;
            -fx-cursor: hand;
        """);
        backBtn.setOnMouseEntered(e -> backBtn.setStyle("""
            -fx-background-color: #f1f3f5;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 20px;
            -fx-font-size: 14px;
            -fx-cursor: hand;
        """));
        backBtn.setOnMouseExited(e -> backBtn.setStyle("""
            -fx-background-color: transparent;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 20px;
            -fx-font-size: 14px;
            -fx-cursor: hand;
        """));
        backBtn.setOnAction(e -> onBack.run());
        return backBtn;
    }

    private HBox createMetaBadge(String icon, String text) {
        HBox badge = new HBox(6);
        badge.setAlignment(Pos.CENTER_LEFT);

        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 18px;");

        Label textLabel = new Label(text);
        textLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #636E72;");

        badge.getChildren().addAll(iconLabel, textLabel);
        return badge;
    }

    // ==================== Ingredients Column ====================
    // Tương đương phần Ingredients trong RecipeDetailsComponent.jsx

    private VBox createIngredientsColumn(List<RecipeIngredient> ingredients) {
        VBox column = new VBox(0);
        column.setMinWidth(240);
        column.setPrefWidth(260);

        Label title = new Label("Ingredients");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");
        title.setPadding(new Insets(0, 0, 16, 0));
        column.getChildren().add(title);

        if (ingredients != null) {
            for (RecipeIngredient ri : ingredients) {
                HBox row = new HBox();
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(10, 0, 10, 0));
                row.setStyle("-fx-border-color: transparent transparent #DFE6E9 transparent; -fx-border-width: 0 0 1 0;");

                Label nameLabel = new Label(capitalize(ri.getName()));
                nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 500; -fx-text-fill: #2D3436;");
                HBox.setHgrow(nameLabel, Priority.ALWAYS);

                String qtyText = ri.getQuantity() != null ? ri.getQuantity() : "";
                String unitText = ri.getUnit() != null && !"pcs".equals(ri.getUnit()) ? " " + ri.getUnit() : "";
                Label qtyLabel = new Label(qtyText + unitText);
                qtyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #636E72;");

                row.getChildren().addAll(nameLabel, qtyLabel);
                column.getChildren().add(row);
            }
        }

        return column;
    }

    // ==================== Instructions Column ====================
    // Tương đương phần Instructions trong RecipeDetailsComponent.jsx

    private VBox createInstructionsColumn(List<String> steps) {
        VBox column = new VBox(16);

        Label title = new Label("Instructions");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");
        title.setPadding(new Insets(0, 0, 4, 0));
        column.getChildren().add(title);

        if (steps != null) {
            int stepNum = 0;
            for (String step : steps) {
                String cleanStep = step.replaceAll("^\\d+\\.\\s*", "").trim();
                if (cleanStep.isEmpty()) continue;
                stepNum++;

                HBox stepRow = new HBox(12);
                stepRow.setAlignment(Pos.TOP_LEFT);

                // Step number circle (giống React: rgba(255,107,107,0.1) background)
                Label numLabel = new Label(String.valueOf(stepNum));
                numLabel.setMinSize(32, 32);
                numLabel.setMaxSize(32, 32);
                numLabel.setAlignment(Pos.CENTER);
                numLabel.setStyle("""
                    -fx-background-color: rgba(255, 107, 107, 0.1);
                    -fx-text-fill: #FF6B6B;
                    -fx-font-weight: 700;
                    -fx-font-size: 14px;
                    -fx-background-radius: 16px;
                """);

                Label stepLabel = new Label(cleanStep);
                stepLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #2D3436;");
                stepLabel.setWrapText(true);
                HBox.setHgrow(stepLabel, Priority.ALWAYS);

                stepRow.getChildren().addAll(numLabel, stepLabel);
                column.getChildren().add(stepRow);
            }
        }

        return column;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
