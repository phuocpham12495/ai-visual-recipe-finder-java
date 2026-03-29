package com.recipefinder.view;

import com.recipefinder.db.DatabaseManager;
import com.recipefinder.model.Recipe;
import com.recipefinder.service.GeminiService;
import javafx.concurrent.Task;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;

import java.io.FileInputStream;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Trang quản lý recipes (CRUD) — tương đương RecipesPage.jsx.
 * Danh sách + phân trang + form create/edit + delete + AI image generation.
 */
public class RecipesView {

    private final DatabaseManager db;
    private final GeminiService geminiService;
    private final Consumer<String> onViewRecipe;

    private VBox recipeListContainer;
    private int currentPage = 1;
    private final int recipesPerPage = 5;
    private List<Recipe> allRecipes;

    // Form state
    private boolean isFormVisible = false;
    private String editingId = null;
    private VBox formContainer;
    private TextField nameField, descField, imageUrlField;
    private TextArea instructionsArea;
    private Button generateImgBtn;

    public RecipesView(DatabaseManager db, GeminiService geminiService, Consumer<String> onViewRecipe) {
        this.db = db;
        this.geminiService = geminiService;
        this.onViewRecipe = onViewRecipe;
    }

    public ScrollPane createView() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(32, 40, 40, 40));
        root.setStyle("-fx-background-color: #F7F9FC;");
        root.setMaxWidth(840);
        root.setAlignment(Pos.TOP_CENTER);

        // ========== Header ==========
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setMaxWidth(800);

        Label title = new Label("Recipe Manager");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");
        HBox.setHgrow(title, Priority.ALWAYS);

        Button addBtn = new Button("➕  Add Recipe");
        addBtn.setStyle("""
            -fx-background-color: #FF6B6B;
            -fx-text-fill: white;
            -fx-font-size: 14px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-padding: 10px 20px;
            -fx-cursor: hand;
        """);
        addBtn.setOnMouseEntered(e -> addBtn.setStyle("""
            -fx-background-color: #ff5252;
            -fx-text-fill: white;
            -fx-font-size: 14px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-padding: 10px 20px;
            -fx-cursor: hand;
        """));
        addBtn.setOnMouseExited(e -> addBtn.setStyle("""
            -fx-background-color: #FF6B6B;
            -fx-text-fill: white;
            -fx-font-size: 14px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-padding: 10px 20px;
            -fx-cursor: hand;
        """));
        addBtn.setOnAction(e -> showCreateForm(root));

        header.getChildren().addAll(title, addBtn);

        // ========== Form Container ==========
        formContainer = new VBox();
        formContainer.setMaxWidth(800);
        formContainer.setVisible(false);
        formContainer.setManaged(false);

        // ========== Recipe List ==========
        recipeListContainer = new VBox(12);
        recipeListContainer.setMaxWidth(800);

        root.getChildren().addAll(header, formContainer, recipeListContainer);

        // Load recipes
        refreshRecipes();

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #F7F9FC;");
        return scrollPane;
    }

    private void refreshRecipes() {
        allRecipes = db.getAllRecipes();
        renderRecipeList();
    }

    private void renderRecipeList() {
        recipeListContainer.getChildren().clear();

        if (allRecipes.isEmpty()) {
            Label empty = new Label("No recipes found in the database.");
            empty.setStyle("-fx-font-size: 16px; -fx-text-fill: #636E72; -fx-padding: 40px;");
            empty.setAlignment(Pos.CENTER);
            recipeListContainer.getChildren().add(empty);
            return;
        }

        int totalPages = (int) Math.ceil((double) allRecipes.size() / recipesPerPage);
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * recipesPerPage;
        int toIndex = Math.min(fromIndex + recipesPerPage, allRecipes.size());

        for (int i = fromIndex; i < toIndex; i++) {
            recipeListContainer.getChildren().add(createRecipeRow(allRecipes.get(i)));
        }

        // Pagination
        if (allRecipes.size() > recipesPerPage) {
            HBox pagination = new HBox(16);
            pagination.setAlignment(Pos.CENTER);
            pagination.setPadding(new Insets(20, 0, 0, 0));

            Button prevBtn = new Button("◀ Previous");
            prevBtn.setDisable(currentPage == 1);
            prevBtn.setStyle("""
                -fx-background-color: transparent;
                -fx-border-color: #DFE6E9;
                -fx-border-radius: 8px;
                -fx-background-radius: 8px;
                -fx-padding: 8px 16px;
                -fx-font-size: 13px;
                -fx-cursor: hand;
            """);
            prevBtn.setOnAction(e -> { currentPage--; renderRecipeList(); });

            Label pageLabel = new Label("Page " + currentPage + " of " + totalPages);
            pageLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #636E72;");

            Button nextBtn = new Button("Next ▶");
            nextBtn.setDisable(currentPage == totalPages);
            nextBtn.setStyle("""
                -fx-background-color: transparent;
                -fx-border-color: #DFE6E9;
                -fx-border-radius: 8px;
                -fx-background-radius: 8px;
                -fx-padding: 8px 16px;
                -fx-font-size: 13px;
                -fx-cursor: hand;
            """);
            nextBtn.setOnAction(e -> { currentPage++; renderRecipeList(); });

            pagination.getChildren().addAll(prevBtn, pageLabel, nextBtn);
            recipeListContainer.getChildren().add(pagination);
        }
    }

    // ==================== Recipe Row ====================
    // Tương đương từng item trong RecipesPage map

    private HBox createRecipeRow(Recipe recipe) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 6, 0, 0, 2);
        """);

        // Thumbnail
        ImageView thumb = new ImageView();
        thumb.setFitWidth(72);
        thumb.setFitHeight(72);
        thumb.setPreserveRatio(false);
        thumb.setSmooth(true);

        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(72, 72);
        clip.setArcWidth(16); clip.setArcHeight(16);
        thumb.setClip(clip);

        try {
            String imageUrl = recipe.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (imageUrl.startsWith("http")) {
                    thumb.setImage(new Image(imageUrl, 72, 72, false, true, true));
                } else {
                    thumb.setImage(new Image(new FileInputStream(imageUrl)));
                }
            }
        } catch (Exception e) { /* fallback */ }

        // Info
        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label nameLabel = new Label(recipe.getName());
        nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #2D3436;");

        Label descLabel = new Label(recipe.getDescription() != null && !recipe.getDescription().isEmpty()
                ? recipe.getDescription() : "No description available.");
        descLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #636E72;");
        descLabel.setWrapText(true);

        info.getChildren().addAll(nameLabel, descLabel);

        // Actions
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button viewBtn = new Button("View");
        viewBtn.setStyle("""
            -fx-background-color: #FF6B6B;
            -fx-text-fill: white;
            -fx-font-size: 13px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-padding: 8px 16px;
            -fx-cursor: hand;
        """);
        viewBtn.setOnAction(e -> onViewRecipe.accept(recipe.getId()));

        Button editBtn = new Button("✏");
        editBtn.setStyle("""
            -fx-background-color: #f1f2f6;
            -fx-text-fill: #2f3640;
            -fx-font-size: 14px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 12px;
            -fx-cursor: hand;
        """);
        editBtn.setOnAction(e -> showEditForm(recipe));

        Button deleteBtn = new Button("🗑");
        deleteBtn.setStyle("""
            -fx-background-color: #ff7675;
            -fx-text-fill: white;
            -fx-font-size: 14px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 12px;
            -fx-cursor: hand;
        """);
        deleteBtn.setOnAction(e -> handleDelete(recipe.getId()));

        actions.getChildren().addAll(viewBtn, editBtn, deleteBtn);

        // Hover
        row.setOnMouseEntered(ev -> row.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 4);
        """));
        row.setOnMouseExited(ev -> row.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 6, 0, 0, 2);
        """));

        row.getChildren().addAll(thumb, info, actions);
        return row;
    }

    // ==================== Create/Edit Form ====================
    // Tương đương renderForm() trong RecipesPage.jsx

    private void showCreateForm(VBox root) {
        editingId = null;
        showForm("Create New Recipe", "", "", "", "");
    }

    private void showEditForm(Recipe recipe) {
        editingId = recipe.getId();
        showForm("Edit Recipe",
                recipe.getName() != null ? recipe.getName() : "",
                recipe.getDescription() != null ? recipe.getDescription() : "",
                recipe.getImageUrl() != null ? recipe.getImageUrl() : "",
                "");
    }

    private void showForm(String formTitle, String name, String desc, String imgUrl, String instructions) {
        formContainer.getChildren().clear();

        VBox form = new VBox(16);
        form.setPadding(new Insets(24));
        form.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12px;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 4);
        """);

        // Title bar
        HBox titleBar = new HBox();
        titleBar.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label(formTitle);
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #2D3436;");
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.setStyle("""
            -fx-background-color: transparent;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 6px;
            -fx-background-radius: 6px;
            -fx-padding: 4px 10px;
            -fx-cursor: hand;
        """);
        closeBtn.setOnAction(e -> {
            formContainer.setVisible(false);
            formContainer.setManaged(false);
        });

        titleBar.getChildren().addAll(titleLabel, closeBtn);

        // Name field
        VBox nameBox = createFieldBox("Recipe Name");
        nameField = new TextField(name);
        nameField.setPromptText("e.g. Delicious Pasta");
        styleTextField(nameField);
        nameBox.getChildren().add(nameField);

        // Description field
        VBox descBox = createFieldBox("Description");
        descField = new TextField(desc);
        descField.setPromptText("Short description...");
        styleTextField(descField);
        descBox.getChildren().add(descField);

        // Image URL field + Generate button
        VBox imgBox = createFieldBox("Image URL");
        HBox imgRow = new HBox(8);

        imageUrlField = new TextField(imgUrl);
        imageUrlField.setPromptText("https://... or local path");
        styleTextField(imageUrlField);
        HBox.setHgrow(imageUrlField, Priority.ALWAYS);

        generateImgBtn = new Button("✨ Generate AI Image");
        generateImgBtn.setStyle("""
            -fx-background-color: transparent;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 16px;
            -fx-font-size: 13px;
            -fx-cursor: hand;
        """);
        generateImgBtn.setOnAction(e -> handleGenerateImage());

        imgRow.getChildren().addAll(imageUrlField, generateImgBtn);
        imgBox.getChildren().add(imgRow);

        // Instructions field
        VBox instrBox = createFieldBox("Instructions (one step per line)");
        instructionsArea = new TextArea(instructions);
        instructionsArea.setPromptText("Step 1...\nStep 2...");
        instructionsArea.setPrefRowCount(4);
        instructionsArea.setStyle("""
            -fx-background-color: #FAFBFC;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 10px;
            -fx-font-size: 14px;
        """);
        instrBox.getChildren().add(instructionsArea);

        // Submit button
        Button submitBtn = new Button(editingId != null ? "Update Recipe" : "Create Recipe");
        submitBtn.setStyle("""
            -fx-background-color: #FF6B6B;
            -fx-text-fill: white;
            -fx-font-size: 14px;
            -fx-font-weight: 600;
            -fx-background-radius: 8px;
            -fx-padding: 10px 24px;
            -fx-cursor: hand;
        """);
        submitBtn.setOnAction(e -> handleSubmit());

        form.getChildren().addAll(titleBar, nameBox, descBox, imgBox, instrBox, submitBtn);
        formContainer.getChildren().add(form);
        formContainer.setVisible(true);
        formContainer.setManaged(true);
    }

    private VBox createFieldBox(String label) {
        VBox box = new VBox(6);
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #2D3436;");
        box.getChildren().add(lbl);
        return box;
    }

    private void styleTextField(TextField field) {
        field.setStyle("""
            -fx-background-color: #FAFBFC;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 10px;
            -fx-font-size: 14px;
        """);
    }

    private void handleSubmit() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Name is required!", ButtonType.OK).showAndWait();
            return;
        }

        String desc = descField.getText().trim();
        String imgUrl = imageUrlField.getText().trim();
        String instr = instructionsArea.getText().trim().replace("\n", "\\n");

        if (editingId != null) {
            db.updateRecipe(editingId, name, desc, instr, imgUrl.isEmpty() ? null : imgUrl);
        } else {
            db.insertRecipe(name, desc, instr, imgUrl.isEmpty() ? null : imgUrl);
        }

        formContainer.setVisible(false);
        formContainer.setManaged(false);
        refreshRecipes();
    }

    private void handleDelete(String id) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this recipe?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.YES) {
            db.deleteRecipe(id);
            refreshRecipes();
        }
    }

    private void handleGenerateImage() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please enter a Recipe Name first!", ButtonType.OK).showAndWait();
            return;
        }

        generateImgBtn.setDisable(true);
        generateImgBtn.setText("Generating...");

        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return geminiService.generateRecipeImage(name);
            }
        };

        task.setOnSucceeded(e -> {
            String path = task.getValue();
            if (path != null) {
                imageUrlField.setText(path);
            } else {
                new Alert(Alert.AlertType.ERROR, "Failed to generate image.", ButtonType.OK).showAndWait();
            }
            generateImgBtn.setDisable(false);
            generateImgBtn.setText("✨ Generate AI Image");
        });

        task.setOnFailed(e -> {
            new Alert(Alert.AlertType.ERROR, "Failed to generate image.", ButtonType.OK).showAndWait();
            generateImgBtn.setDisable(false);
            generateImgBtn.setText("✨ Generate AI Image");
        });

        new Thread(task).start();
    }
}
