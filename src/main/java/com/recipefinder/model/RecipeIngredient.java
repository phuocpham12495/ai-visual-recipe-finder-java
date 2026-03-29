package com.recipefinder.model;

/**
 * Model liên kết recipe ↔ ingredient — tương ứng bảng "recipe_ingredients" kết hợp JOIN.
 */
public class RecipeIngredient {
    private String recipeId;
    private String ingredientId;
    private String name;       // tên nguyên liệu (từ JOIN)
    private String quantity;
    private String unit;

    public RecipeIngredient() {}

    public RecipeIngredient(String recipeId, String ingredientId, String name, String quantity, String unit) {
        this.recipeId = recipeId;
        this.ingredientId = ingredientId;
        this.name = name;
        this.quantity = quantity;
        this.unit = unit;
    }

    public String getRecipeId() { return recipeId; }
    public void setRecipeId(String recipeId) { this.recipeId = recipeId; }

    public String getIngredientId() { return ingredientId; }
    public void setIngredientId(String ingredientId) { this.ingredientId = ingredientId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getQuantity() { return quantity; }
    public void setQuantity(String quantity) { this.quantity = quantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
}
