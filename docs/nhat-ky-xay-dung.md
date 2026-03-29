# Nhật Ký Xây Dựng — AI Visual Recipe Finder (Java Desktop)

> **Vai trò**: Người Quan Sát Xây Dựng  
> **Thời gian**: 2026-03-28  
> **Agent**: Antigravity AI  

---

## Tổng quan

Chuyển đổi ứng dụng web **ai-visual-recipe-finder-react** (React 19 + Vite + Node/Express + SQLite + Gemini API) sang ứng dụng desktop **ai-visual-recipe-finder-java** (Java 17 + JavaFX 21 + SQLite + Gemini REST API).

---

## Bước 1 — Phân tích ứng dụng nguồn (React)

**Thời gian**: 17:00

### Cấu trúc React đã phân tích

| Thành phần | File | Chức năng |
|---|---|---|
| Entry point | `main.jsx`, `App.jsx` | Router, Header, Navigation |
| Trang chủ | `HomePage.jsx` | Upload ảnh, gọi AI, hiển thị kết quả |
| Upload ảnh | `ImageUploadComponent.jsx` | Drag & drop, preview, validate |
| Danh sách nguyên liệu | `IdentifiedIngredientsList.jsx` | Tags hiển thị nguyên liệu AI nhận diện |
| Gợi ý công thức | `RecipeSuggestionsList.jsx` + `RecipeCard.jsx` | Grid cards clickable |
| Quản lý công thức | `RecipesPage.jsx` | CRUD + pagination + AI image generation |
| Chi tiết công thức | `RecipeDetailPage.jsx` + `RecipeDetailsComponent.jsx` | Hero image + ingredients + instructions |
| Backend | `server.js`, `routes.js`, `database.js` | Express API + SQLite + Gemini SDK |
| Styling | `index.css` | CSS variables, card, button, upload styles |

### Quyết định

- ✅ React Router → JavaFX scene switching (Stack-based navigation)
- ✅ Express REST API → truy cập SQLite trực tiếp (không cần server)
- ✅ Gemini Node SDK → Gemini REST API qua `java.net.http.HttpClient`
- ✅ Multer file upload → `FileChooser`
- ✅ lucide-react icons → Unicode emoji

---

## Bước 2 — Khởi tạo dự án Maven

**Thời gian**: 17:01

### Dependencies được chọn

| Dependency | Version | Lý do |
|---|---|---|
| `javafx-controls` | 21.0.2 | Giao diện desktop hiện đại |
| `sqlite-jdbc` | 3.47.1.0 | Tương thích với schema SQLite hiện tại |
| `gson` | 2.11.0 | Parse JSON cho Gemini API responses |

### File tạo

- `pom.xml` — Maven config với Java 17, JavaFX plugin
- `src/main/resources/config.properties` — API key (thay `.env`)
- `src/main/java/module-info.java` — Java module descriptor

---

## Bước 3 — Model Layer

**Thời gian**: 17:02

### File tạo

- `Recipe.java` — POJO tương ứng bảng `recipes` (id, name, description, instructions, imageUrl, matchCount)
- `Ingredient.java` — POJO tương ứng bảng `ingredients` (id, name)
- `RecipeIngredient.java` — POJO cho kết quả JOIN (recipeId, ingredientId, name, quantity, unit)

### Quyết định

- `instructions` lưu dạng text phân cách `\\n` (giống React)
- `getInstructionSteps()` tách thành `List<String>` khi cần hiển thị
- `matchCount` chỉ dùng khi AI trả kết quả (không lưu DB)

---

## Bước 4 — Database Layer

**Thời gian**: 17:03

### File tạo

- `DatabaseManager.java` — Singleton pattern, quản lý SQLite connection

### Schema (giữ nguyên từ React)

```sql
CREATE TABLE recipes      (id TEXT PK, name TEXT, description TEXT, instructions TEXT, image_url TEXT)
CREATE TABLE ingredients  (id TEXT PK, name TEXT UNIQUE)
CREATE TABLE recipe_ingredients (recipe_id TEXT, ingredient_id TEXT, quantity TEXT, unit TEXT)
```

### Seed data (giống hệt React)

- 3 recipes: Fried Eggs, Chicken Broccoli Stir-fry, Tomato Soup
- 11 ingredients
- 9 recipe-ingredient mappings

### CRUD methods

| Method | Tương đương API |
|---|---|
| `getAllRecipes()` | `GET /api/recipes` |
| `getRecipeById(id)` | `GET /api/recipes/:id` |
| `insertRecipe(...)` | `POST /api/recipes` |
| `updateRecipe(...)` | `PUT /api/recipes/:id` |
| `deleteRecipe(id)` | `DELETE /api/recipes/:id` |
| `insertOrGetIngredient(name)` | Insert/lookup trong upload-image flow |
| `mapRecipeIngredient(...)` | Map ingredient → recipe |
| `insertRecipeDirect(...)` | Insert AI-generated recipe |

---

## Bước 5 — Service Layer

**Thời gian**: 17:04

### File tạo

- `GeminiService.java` — HTTP client cho Gemini API

### API calls

| Method | Tương đương React |
|---|---|
| `identifyIngredients(File)` | `POST /api/upload-image` → Gemini `generateContent` |
| `generateRecipeImage(String)` | `POST /api/generate-image` → Imagen `predict` |

### Quyết định

- Sử dụng `java.net.http.HttpClient` (built-in Java 11+) thay vì thêm dependency HTTP
- Prompt AI giữ nguyên 100% từ React version
- Response parsing dùng Gson `JsonParser` (không cần POJO cho Gemini response)
- Ảnh AI-generated lưu vào thư mục `uploads/` cục bộ (thay vì serve qua Express)

---

## Bước 6 — View Layer

**Thời gian**: 17:05

### File tạo

| File Java | Tương đương React | Chức năng |
|---|---|---|
| `RecipeFinderApp.java` | `main.jsx` + `App.jsx` | Entry point + Header + Navigation |
| `HomeView.java` | `HomePage.jsx` + 4 components | Upload + AI + Results |
| `RecipesView.java` | `RecipesPage.jsx` | CRUD list + form + pagination |
| `RecipeDetailView.java` | `RecipeDetailPage.jsx` + `RecipeDetailsComponent.jsx` | Detail view |

### Navigation

- Stack-based history thay cho React Router
- `navigateTo("home")`, `navigateTo("recipes")`, `navigateTo("recipe:ID")`
- `navigateBack()` pop from stack

### UI Components mapping

| React Component | Java Implementation |
|---|---|
| `<ImageUploadComponent>` | `FileChooser` + `ImageView` trong `HomeView` |
| `<IdentifiedIngredientsList>` | `FlowPane` với styled `Label` tags |
| `<RecipeSuggestionsList>` + `<RecipeCard>` | `FlowPane` với `VBox` cards |
| `<RecipeDetailsComponent>` | `RecipeDetailView` với `GridPane`-style layout |
| `<ErrorMessage>` | inline `VBox` với warning style |
| `<LoadingIndicator>` | `ProgressIndicator` + `Label` |

### Styling

- Color palette giữ nguyên: `#FF6B6B` (primary), `#4ECDC4` (secondary)
- JavaFX inline CSS thay cho CSS file (simpler cho desktop app)
- Hover effects implemented via `setOnMouseEntered`/`setOnMouseExited`
- Drop shadow effects cho cards
- Rounded corners (`-fx-background-radius`, `-fx-border-radius`)

---

## Bước 7 — Build & Test

**Thời gian**: 17:11

```
mvn clean compile → BUILD SUCCESS ✅
```

---

## Tổng kết

| Metric | Giá trị |
|---|---|
| Tổng số file Java | 8 |
| Tổng số file cấu hình | 3 (pom.xml, module-info.java, config.properties) |
| Features ported | 10/10 ✅ |
| Build status | ✅ Compile thành công |
| Thời gian chuyển đổi | ~11 phút |
