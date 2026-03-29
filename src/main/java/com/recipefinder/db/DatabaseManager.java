package com.recipefinder.db;

import com.recipefinder.model.Recipe;
import com.recipefinder.model.RecipeIngredient;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Quản lý kết nối SQLite và thao tác CRUD.
 * Tương đương: database.js + phần DB trong routes.js (React).
 */
public class DatabaseManager {

    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {
        try {
            // Lưu DB cùng thư mục ứng dụng
            String dbPath = new File("recipes.db").getAbsolutePath();
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            System.out.println("Connected to SQLite database: " + dbPath);
            initDb();
        } catch (SQLException e) {
            System.err.println("Error opening database: " + e.getMessage());
        }
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    // ==================== Schema Init ====================

    private void initDb() {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS recipes (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    description TEXT,
                    instructions TEXT NOT NULL,
                    image_url TEXT
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS ingredients (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL UNIQUE
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS recipe_ingredients (
                    recipe_id TEXT NOT NULL,
                    ingredient_id TEXT NOT NULL,
                    quantity TEXT,
                    unit TEXT,
                    PRIMARY KEY (recipe_id, ingredient_id),
                    FOREIGN KEY(recipe_id) REFERENCES recipes(id),
                    FOREIGN KEY(ingredient_id) REFERENCES ingredients(id)
                )
            """);

            // Kiểm tra và seed dữ liệu mẫu
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM recipes")) {
                if (rs.next() && rs.getInt("count") == 0) {
                    seedData();
                }
            }
        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
        }
    }

    private void seedData() {
        System.out.println("Seeding initial data...");
        try {
            // Recipes
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO recipes (id, name, description, instructions, image_url) VALUES (?, ?, ?, ?, ?)")) {
                insertRecipe(ps, "R1", "Fried Eggs", "Classic sunny-side up eggs",
                        "1. Heat oil in pan.\\n2. Crack eggs.\\n3. Fry until whites are set.\\n4. Sprinkle salt.",
                        "https://images.unsplash.com/photo-1525351484163-7529414344d8?w=800&q=80");
                insertRecipe(ps, "R2", "Chicken Broccoli Stir-fry", "Healthy and quick stir-fry",
                        "1. Cut chicken into cubes.\\n2. Stir fry chicken until brown.\\n3. Add broccoli and soy sauce.\\n4. Cook for 5 mins.",
                        "https://images.unsplash.com/photo-1603133872878-684f208fb84b?w=800&q=80");
                insertRecipe(ps, "R3", "Tomato Soup", "Warm and comforting soup",
                        "1. Chop tomatoes and onion.\\n2. Sauté garlic and onion.\\n3. Add tomatoes and simmer.\\n4. Blend until smooth.",
                        "https://images.unsplash.com/photo-1547592180-85f173990554?w=800&q=80");
            }

            // Ingredients
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO ingredients (id, name) VALUES (?, ?)")) {
                String[][] ings = {
                    {"I1","egg"}, {"I2","oil"}, {"I3","salt"}, {"I4","chicken breast"},
                    {"I5","broccoli"}, {"I6","soy sauce"}, {"I7","tomato"},
                    {"I8","garlic"}, {"I9","onion"}, {"I10","carrot"}, {"I11","potato"}
                };
                for (String[] ing : ings) {
                    ps.setString(1, ing[0]);
                    ps.setString(2, ing[1]);
                    ps.executeUpdate();
                }
            }

            // Recipe ↔ Ingredient mapping
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO recipe_ingredients (recipe_id, ingredient_id, quantity, unit) VALUES (?, ?, ?, ?)")) {
                String[][] maps = {
                    {"R1","I1","2","pcs"}, {"R1","I2","1","tbsp"}, {"R1","I3","1","pinch"},
                    {"R2","I4","200","g"}, {"R2","I5","100","g"}, {"R2","I6","2","tbsp"},
                    {"R3","I7","3","pcs"}, {"R3","I8","2","cloves"}, {"R3","I9","1","pcs"}
                };
                for (String[] m : maps) {
                    ps.setString(1, m[0]); ps.setString(2, m[1]);
                    ps.setString(3, m[2]); ps.setString(4, m[3]);
                    ps.executeUpdate();
                }
            }

            System.out.println("Seed data inserted successfully.");
        } catch (SQLException e) {
            System.err.println("Error seeding data: " + e.getMessage());
        }
    }

    private void insertRecipe(PreparedStatement ps, String id, String name, String desc, String inst, String img) throws SQLException {
        ps.setString(1, id); ps.setString(2, name); ps.setString(3, desc);
        ps.setString(4, inst); ps.setString(5, img);
        ps.executeUpdate();
    }

    // ==================== Recipe CRUD ====================

    /** Lấy tất cả recipes (danh sách tóm tắt) — tương đương GET /api/recipes */
    public List<Recipe> getAllRecipes() {
        List<Recipe> list = new ArrayList<>();
        String sql = "SELECT id, name, description, image_url FROM recipes ORDER BY id DESC";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Recipe r = new Recipe();
                r.setId(rs.getString("id"));
                r.setName(rs.getString("name"));
                r.setDescription(rs.getString("description"));
                r.setImageUrl(rs.getString("image_url"));
                list.add(r);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching recipes: " + e.getMessage());
        }
        return list;
    }

    /** Lấy chi tiết recipe kèm ingredients — tương đương GET /api/recipes/:id */
    public Recipe getRecipeById(String id) {
        Recipe recipe = null;
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM recipes WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    recipe = new Recipe();
                    recipe.setId(rs.getString("id"));
                    recipe.setName(rs.getString("name"));
                    recipe.setDescription(rs.getString("description"));
                    recipe.setInstructions(rs.getString("instructions"));
                    recipe.setImageUrl(rs.getString("image_url"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching recipe: " + e.getMessage());
        }

        if (recipe != null) {
            recipe.setIngredients(getRecipeIngredients(id));
        }
        return recipe;
    }

    /** Lấy danh sách ingredients của recipe */
    public List<RecipeIngredient> getRecipeIngredients(String recipeId) {
        List<RecipeIngredient> list = new ArrayList<>();
        String sql = """
            SELECT i.name, ri.quantity, ri.unit
            FROM recipe_ingredients ri
            JOIN ingredients i ON ri.ingredient_id = i.id
            WHERE ri.recipe_id = ?
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, recipeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RecipeIngredient ri = new RecipeIngredient();
                    ri.setRecipeId(recipeId);
                    ri.setName(rs.getString("name"));
                    ri.setQuantity(rs.getString("quantity"));
                    ri.setUnit(rs.getString("unit"));
                    list.add(ri);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching ingredients: " + e.getMessage());
        }
        return list;
    }

    /** Thêm recipe mới — tương đương POST /api/recipes */
    public String insertRecipe(String name, String description, String instructions, String imageUrl) {
        String id = "REC_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
        String sql = "INSERT INTO recipes (id, name, description, instructions, image_url) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, name);
            ps.setString(3, description != null ? description : "");
            ps.setString(4, instructions != null ? instructions : "");
            ps.setString(5, imageUrl != null ? imageUrl : "https://placehold.co/800x600?text=Recipe");
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting recipe: " + e.getMessage());
            return null;
        }
        return id;
    }

    /** Cập nhật recipe — tương đương PUT /api/recipes/:id */
    public boolean updateRecipe(String id, String name, String description, String instructions, String imageUrl) {
        String sql = "UPDATE recipes SET name = COALESCE(?, name), description = COALESCE(?, description), " +
                     "instructions = COALESCE(?, instructions), image_url = COALESCE(?, image_url) WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setString(3, instructions);
            ps.setString(4, imageUrl);
            ps.setString(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating recipe: " + e.getMessage());
            return false;
        }
    }

    /** Xóa recipe + xóa ảnh local nếu có — tương đương DELETE /api/recipes/:id */
    public boolean deleteRecipe(String id) {
        // Tìm ảnh để xóa file local
        try (PreparedStatement ps = connection.prepareStatement("SELECT image_url FROM recipes WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String imageUrl = rs.getString("image_url");
                    if (imageUrl != null && imageUrl.contains("uploads")) {
                        // Xóa file local
                        String fileName = imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
                        if (fileName.contains("\\")) {
                            fileName = fileName.substring(fileName.lastIndexOf("\\") + 1);
                        }
                        File imgFile = new File("uploads", fileName);
                        if (imgFile.exists()) {
                            imgFile.delete();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Warning: could not check image for deletion: " + e.getMessage());
        }

        // Xóa recipe_ingredients trước (FK constraint)
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM recipe_ingredients WHERE recipe_id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error deleting recipe ingredients: " + e.getMessage());
            return false;
        }

        // Xóa recipe
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM recipes WHERE id = ?")) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting recipe: " + e.getMessage());
            return false;
        }
    }

    // ==================== Ingredient helpers (dùng khi AI trả kết quả) ====================

    /** Insert ingredient, bỏ qua nếu đã tồn tại */
    public String insertOrGetIngredient(String name) {
        String lowerName = name.toLowerCase();
        // Kiểm tra đã tồn tại
        try (PreparedStatement ps = connection.prepareStatement("SELECT id FROM ingredients WHERE name = ?")) {
            ps.setString(1, lowerName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("id");
            }
        } catch (SQLException e) { /* ignore */ }

        // Insert mới
        String id = "ING_" + (int)(Math.random() * 1000000);
        try (PreparedStatement ps = connection.prepareStatement("INSERT OR IGNORE INTO ingredients (id, name) VALUES (?, ?)")) {
            ps.setString(1, id);
            ps.setString(2, lowerName);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting ingredient: " + e.getMessage());
        }
        return id;
    }

    /** Map ingredient vào recipe */
    public void mapRecipeIngredient(String recipeId, String ingredientId, String quantity, String unit) {
        String sql = "INSERT INTO recipe_ingredients (recipe_id, ingredient_id, quantity, unit) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, recipeId); ps.setString(2, ingredientId);
            ps.setString(3, quantity); ps.setString(4, unit);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error mapping recipe ingredient: " + e.getMessage());
        }
    }

    /** Insert recipe trực tiếp (dùng khi AI tạo recipe) */
    public void insertRecipeDirect(String id, String name, String description, String instructions, String imageUrl) {
        String sql = "INSERT INTO recipes (id, name, description, instructions, image_url) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, id); ps.setString(2, name); ps.setString(3, description);
            ps.setString(4, instructions); ps.setString(5, imageUrl);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting AI recipe: " + e.getMessage());
        }
    }
}
