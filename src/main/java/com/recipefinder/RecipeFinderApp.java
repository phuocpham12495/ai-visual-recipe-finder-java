package com.recipefinder;

import com.recipefinder.db.DatabaseManager;
import com.recipefinder.service.GeminiService;
import com.recipefinder.view.HomeView;
import com.recipefinder.view.RecipeDetailView;
import com.recipefinder.view.RecipesView;
import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.Properties;
import java.util.Stack;

/**
 * Entry point JavaFX Application — tương đương main.jsx + App.jsx.
 *
 * Quản lý navigation (Home / Manage Recipes / Recipe Detail)
 * thay cho React Router.
 */
public class RecipeFinderApp extends Application {

    private BorderPane mainLayout;
    private StackPane contentArea;
    private GeminiService geminiService;
    private DatabaseManager db;
    private Stage primaryStage;

    // Simple navigation history
    private final Stack<String> navHistory = new Stack<>();

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        // Load config
        String apiKey = loadApiKey();
        geminiService = new GeminiService(apiKey);
        db = DatabaseManager.getInstance();

        // Main layout
        mainLayout = new BorderPane();
        mainLayout.setStyle("-fx-background-color: #F7F9FC;");

        // Header — tương đương app-header trong App.jsx
        HBox header = createHeader();
        mainLayout.setTop(header);

        // Content area
        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color: #F7F9FC;");
        mainLayout.setCenter(contentArea);

        // Start with home view
        navigateTo("home");

        Scene scene = new Scene(mainLayout, 1080, 760);
        stage.setTitle("AI Visual Recipe Finder");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.show();
    }

    // ==================== Header ====================
    // Tương đương <header className="app-header"> trong App.jsx

    private HBox createHeader() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 28, 16, 28));
        header.setStyle("""
            -fx-background-color: white;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.06), 6, 0, 0, 2);
        """);

        // Logo + title
        Label logo = new Label("👨‍🍳");
        logo.setStyle("-fx-font-size: 26px;");

        Label title = new Label("AI Visual Recipe Finder");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #FF6B6B;");
        title.setCursor(javafx.scene.Cursor.HAND);
        title.setOnMouseClicked(e -> navigateTo("home"));

        HBox logoBox = new HBox(8, logo, title);
        logoBox.setAlignment(Pos.CENTER_LEFT);
        logoBox.setCursor(javafx.scene.Cursor.HAND);
        logoBox.setOnMouseClicked(e -> navigateTo("home"));
        HBox.setHgrow(logoBox, Priority.ALWAYS);

        // Nav buttons — tương đương <nav> trong App.jsx
        Button recipesBtn = new Button("📚  Manage Recipes");
        recipesBtn.setStyle("""
            -fx-background-color: transparent;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 20px;
            -fx-font-size: 14px;
            -fx-font-weight: 500;
            -fx-cursor: hand;
        """);
        recipesBtn.setOnMouseEntered(e -> recipesBtn.setStyle("""
            -fx-background-color: #f1f3f5;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 20px;
            -fx-font-size: 14px;
            -fx-font-weight: 500;
            -fx-cursor: hand;
        """));
        recipesBtn.setOnMouseExited(e -> recipesBtn.setStyle("""
            -fx-background-color: transparent;
            -fx-border-color: #DFE6E9;
            -fx-border-radius: 8px;
            -fx-background-radius: 8px;
            -fx-padding: 8px 20px;
            -fx-font-size: 14px;
            -fx-font-weight: 500;
            -fx-cursor: hand;
        """));
        recipesBtn.setOnAction(e -> navigateTo("recipes"));

        header.getChildren().addAll(logoBox, recipesBtn);
        return header;
    }

    // ==================== Navigation ====================
    // Thay thế React Router

    private void navigateTo(String page) {
        navHistory.push(page);
        contentArea.getChildren().clear();

        switch (page) {
            case "home" -> {
                HomeView homeView = new HomeView(geminiService, this::navigateToRecipeDetail);
                contentArea.getChildren().add(homeView.createView(primaryStage));
            }
            case "recipes" -> {
                RecipesView recipesView = new RecipesView(db, geminiService, this::navigateToRecipeDetail);
                contentArea.getChildren().add(recipesView.createView());
            }
            default -> {
                // Assume it's a recipe ID for detail view
                if (page.startsWith("recipe:")) {
                    String recipeId = page.substring("recipe:".length());
                    RecipeDetailView detailView = new RecipeDetailView(db, this::navigateBack);
                    contentArea.getChildren().add(detailView.createView(recipeId));
                }
            }
        }
    }

    private void navigateToRecipeDetail(String recipeId) {
        navigateTo("recipe:" + recipeId);
    }

    private void navigateBack() {
        if (navHistory.size() > 1) {
            navHistory.pop(); // remove current
            String prev = navHistory.pop(); // get previous (will be re-pushed in navigateTo)
            navigateTo(prev);
        } else {
            navigateTo("home");
        }
    }

    // ==================== Config ====================

    private String loadApiKey() {
        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                props.load(is);
                return props.getProperty("GEMINI_API_KEY", "");
            }
        } catch (Exception e) {
            System.err.println("Warning: could not load config.properties: " + e.getMessage());
        }
        return "";
    }

    public static void main(String[] args) {
        launch(args);
    }
}
