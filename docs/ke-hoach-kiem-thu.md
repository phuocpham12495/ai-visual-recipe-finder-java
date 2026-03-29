# Kế Hoạch Kiểm Thử — AI Visual Recipe Finder Java

> **Vai trò**: Kiến Trúc Sư QA  
> **Thời gian**: 2026-03-28  

---

## 1. Unit Test — Mẫu cho mỗi module

### 1.1 Model Tests

```java
// RecipeTest.java
@Test
void testGetInstructionSteps() {
    Recipe r = new Recipe("R1", "Test", "Desc", "Step 1\\nStep 2\\nStep 3", null);
    List<String> steps = r.getInstructionSteps();
    assertEquals(3, steps.size());
    assertEquals("Step 1", steps.get(0));
}

@Test
void testEmptyInstructions() {
    Recipe r = new Recipe("R1", "Test", "Desc", "", null);
    assertTrue(r.getInstructionSteps().isEmpty());
}
```

### 1.2 DatabaseManager Tests

```java
// DatabaseManagerTest.java
@Test
void testSeedData() {
    DatabaseManager db = DatabaseManager.getInstance();
    List<Recipe> recipes = db.getAllRecipes();
    assertTrue(recipes.size() >= 3); // Ít nhất 3 recipes seed
}

@Test
void testInsertAndGetRecipe() {
    DatabaseManager db = DatabaseManager.getInstance();
    String id = db.insertRecipe("Test Recipe", "Test Description", "Step 1\\nStep 2", null);
    assertNotNull(id);
    Recipe r = db.getRecipeById(id);
    assertEquals("Test Recipe", r.getName());
}

@Test
void testUpdateRecipe() {
    DatabaseManager db = DatabaseManager.getInstance();
    String id = db.insertRecipe("Original", "Desc", "Steps", null);
    boolean updated = db.updateRecipe(id, "Updated", null, null, null);
    assertTrue(updated);
    Recipe r = db.getRecipeById(id);
    assertEquals("Updated", r.getName());
}

@Test
void testDeleteRecipe() {
    DatabaseManager db = DatabaseManager.getInstance();
    String id = db.insertRecipe("ToDelete", "Desc", "Steps", null);
    boolean deleted = db.deleteRecipe(id);
    assertTrue(deleted);
    assertNull(db.getRecipeById(id));
}

@Test
void testGetRecipeIngredients() {
    DatabaseManager db = DatabaseManager.getInstance();
    List<RecipeIngredient> ings = db.getRecipeIngredients("R1"); // Fried Eggs
    assertFalse(ings.isEmpty());
    assertTrue(ings.stream().anyMatch(i -> "egg".equals(i.getName())));
}
```

### 1.3 GeminiService Tests

```java
// GeminiServiceTest.java (Integration — cần API key thật)
@Test
void testIdentifyIngredients_withValidImage() throws Exception {
    GeminiService service = new GeminiService("REAL_API_KEY");
    File testImage = new File("test-resources/food-image.jpg");
    Map<String, Object> result = service.identifyIngredients(testImage);
    assertNotNull(result.get("identifiedIngredients"));
    assertNotNull(result.get("suggestedRecipes"));
}

@Test
void testGetMimeType() {
    // Private method test via reflection hoặc package-private
    assertEquals("image/png", getMimeType("photo.png"));
    assertEquals("image/jpeg", getMimeType("photo.jpg"));
    assertEquals("image/webp", getMimeType("photo.webp"));
}
```

---

## 2. Integration Test — Kịch bản

### 2.1 Database + Model Integration

| # | Kịch bản | Input | Expected Output |
|---|---|---|---|
| IT-01 | Seed data loaded | App starts | 3 recipes, 11 ingredients in DB |
| IT-02 | CRUD flow | Insert → Update → Delete | All operations succeed, DB consistent |
| IT-03 | Ingredient mapping | Insert recipe + ingredients | JOIN query returns correct ingredients |
| IT-04 | Duplicate ingredient | Insert same ingredient name 2× | Only 1 row in ingredients table |

### 2.2 GeminiService + Database Integration

| # | Kịch bản | Input | Expected Output |
|---|---|---|---|
| IT-05 | AI identify + save | Upload ảnh thực phẩm | Recipes saved to DB, ingredients mapped |
| IT-06 | AI no food found | Upload ảnh không có thực phẩm | Empty lists returned |
| IT-07 | AI image generation | Generate image for "Pasta" | JPG file created in uploads/ |

---

## 3. E2E Test — Luồng User Stories

### US-01: Tìm công thức từ ảnh

```
GIVEN người dùng ở trang Home
WHEN  nhấn "Click to browse files" → chọn ảnh nguyên liệu
AND   nhấn "Identify Ingredients"
THEN  hiển thị loading indicator
AND   sau 3-8s, hiển thị danh sách nguyên liệu (tags)
AND   hiển thị 2 recipe cards dưới "Suggested Recipes"
```

### US-02: Xem chi tiết công thức

```
GIVEN đã có kết quả gợi ý từ US-01
WHEN  nhấn vào recipe card
THEN  chuyển sang trang chi tiết
AND   hiển thị ảnh lớn, ingredients, instructions (numbered)
WHEN  nhấn "Back"
THEN  quay lại trang trước
```

### US-03: Quản lý công thức (CRUD)

```
GIVEN người dùng ở trang Home
WHEN  nhấn "Manage Recipes"
THEN  hiển thị danh sách recipes với pagination (5/page)

WHEN  nhấn "Add Recipe" → điền form → nhấn "Create Recipe"
THEN  recipe mới xuất hiện trong danh sách

WHEN  nhấn ✏ (Edit) → sửa tên → nhấn "Update Recipe"
THEN  tên recipe được cập nhật

WHEN  nhấn 🗑 (Delete) → xác nhận "Yes"
THEN  recipe bị xóa khỏi danh sách
```

### US-04: Tạo ảnh AI

```
GIVEN form Create/Edit đang mở
WHEN  nhập "Pasta" vào Recipe Name
AND   nhấn "Generate AI Image"
THEN  nút chuyển thành "Generating..."
AND   sau 5-12s, Image URL được điền tự động
AND   file ảnh tạo trong uploads/
```

---

## 4. CI/CD Pipeline (đề xuất)

```yaml
# .github/workflows/build.yml
name: Build & Test
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Build
        run: mvn clean compile
      - name: Test
        run: mvn test
        env:
          GEMINI_API_KEY: ${{ secrets.GEMINI_API_KEY }}
```

> **Lưu ý**: UI tests (E2E) cần headless JavaFX environment (TestFX + Monocle).
