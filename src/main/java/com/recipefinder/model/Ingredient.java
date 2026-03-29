package com.recipefinder.model;

/**
 * Model nguyên liệu — tương ứng bảng "ingredients" trong SQLite.
 */
public class Ingredient {
    private String id;
    private String name;

    public Ingredient() {}

    public Ingredient(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
