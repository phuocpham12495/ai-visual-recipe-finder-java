# Hướng Dẫn Developer — AI Visual Recipe Finder Java

> **Vai trò**: Mentor Lập Trình Viên Cao Cấp  
> **Thời gian**: 2026-03-28  

---

## 1. Điểm vào → Duyệt cây component

### Entry Point

```java
// RecipeFinderApp.java — tương đương main.jsx + App.jsx
public class RecipeFinderApp extends Application {
    @Override
    public void start(Stage stage) {
        // 1. Load API key từ config.properties
        String apiKey = loadApiKey();
        
        // 2. Khởi tạo services
        geminiService = new GeminiService(apiKey);
        db = DatabaseManager.getInstance();
        
        // 3. Tạo layout: Header (top) + Content (center)
        mainLayout = new BorderPane();
        mainLayout.setTop(createHeader());
        mainLayout.setCenter(contentArea);
        
        // 4. Navigate đến Home
        navigateTo("home");
    }
}
```

### Cây Component (tương đương React component tree)

```
RecipeFinderApp (Application)
├── Header (HBox)
│   ├── Logo + Title (Label, clickable → home)
│   └── "Manage Recipes" button (→ recipes)
│
└── ContentArea (StackPane) ← scene switching
    │
    ├── HomeView (ScrollPane)
    │   ├── HeaderSection (VBox: title + subtitle)
    │   ├── UploadCard (VBox)
    │   │   ├── UploadZone (VBox: FileChooser trigger)
    │   │   │   ├── Placeholder (icon + text) hoặc
    │   │   │   └── PreviewImage (ImageView)
    │   │   └── IdentifyButton
    │   ├── LoadingBox (HBox: ProgressIndicator + Label)
    │   └── ResultsContainer (VBox)
    │       ├── IngredientsSection (VBox + FlowPane tags)
    │       └── RecipeSuggestionsSection (VBox + FlowPane cards)
    │           └── RecipeCard[] (VBox: image + name + badge)
    │
    ├── RecipesView (ScrollPane)
    │   ├── Header (HBox: title + "Add Recipe" button)
    │   ├── FormContainer (VBox, toggle visibility)
    │   │   └── Form (VBox: titlebar + fields + submit)
    │   │       ├── NameField, DescField (TextField)
    │   │       ├── ImageUrlField + GenerateImgBtn
    │   │       └── InstructionsArea (TextArea)
    │   └── RecipeListContainer (VBox)
    │       ├── RecipeRow[] (HBox: thumb + info + actions)
    │       └── Pagination (HBox: prev + page + next)
    │
    └── RecipeDetailView (ScrollPane)
        ├── BackButton
        └── Card (VBox)
            ├── HeroImage (ImageView)
            └── Content (VBox)
                ├── Name (Label, #FF6B6B)
                ├── Description (Label)
                ├── MetaRow (HBox: time + servings + difficulty)
                └── Grid (HBox)
                    ├── IngredientsColumn (VBox: title + list items)
                    └── InstructionsColumn (VBox: title + numbered steps)
```

---

## 2. Luồng quản lý state

### React vs Java state management

| React | Java | Cách thức |
|---|---|---|
| `useState(file)` | `File selectedFile` field | Instance variable |
| `useState(recipes)` | `List<Recipe> allRecipes` | Instance variable |
| `useState(isLoading)` | `loadingBox.setVisible(true/false)` | UI visibility toggle |
| `useState(error)` | `showError(message)` | Dynamic VBox add |
| `useEffect(() => fetch)` | Constructor / method call | Eager loading |

### Quan trọng: Thread safety

```java
// ❌ KHÔNG gọi API trên JavaFX Application Thread (sẽ freeze UI)
geminiService.identifyIngredients(file); // BLOCKS!

// ✅ ĐÚNG: dùng javafx.concurrent.Task
Task<Map<String, Object>> task = new Task<>() {
    @Override
    protected Map<String, Object> call() throws Exception {
        return geminiService.identifyIngredients(selectedFile);
    }
};
task.setOnSucceeded(ev -> {
    // Update UI ở đây (trên FX thread)
    Map<String, Object> result = task.getValue();
    // ...
});
new Thread(task).start();
```

---

## 3. Chiến lược fetch và cache dữ liệu

### Database access pattern

```java
// Truy cập trực tiếp SQLite (không qua HTTP như React)
// React:  axios.get('http://localhost:3001/api/recipes')
// Java:   DatabaseManager.getInstance().getAllRecipes()

// Singleton pattern đảm bảo single connection
DatabaseManager db = DatabaseManager.getInstance();
List<Recipe> recipes = db.getAllRecipes();        // lightweight (no ingredients)
Recipe detail = db.getRecipeById("R1");           // full + JOIN ingredients
```

### API access pattern (Gemini)

```java
// GeminiService sử dụng java.net.http.HttpClient
// Mỗi call tạo HTTP request mới (stateless)
GeminiService gemini = new GeminiService(apiKey);
Map<String, Object> result = gemini.identifyIngredients(imageFile);
String imagePath = gemini.generateRecipeImage("Pasta");
```

### Caching

- **Không có cache** hiện tại (đủ nhanh cho desktop app)
- JavaFX `Image` constructor hỗ trợ `backgroundLoading=true` cho async loading
- Có thể thêm `Map<String, Image>` cache nếu cần

---

## 4. Các mẫu thiết kế chính

### 4.1 Singleton (DatabaseManager)

```java
// Lý do: SQLite single-writer, đảm bảo 1 connection duy nhất
public static synchronized DatabaseManager getInstance() {
    if (instance == null) instance = new DatabaseManager();
    return instance;
}
```

### 4.2 Consumer callback (Navigation)

```java
// Thay cho React Router: truyền callback function giữa views
// HomeView nhận onViewRecipe callback
HomeView homeView = new HomeView(geminiService, this::navigateToRecipeDetail);

// Khi user click recipe card
card.setOnMouseClicked(e -> onViewRecipe.accept(recipe.getId()));
```

### 4.3 Task pattern (Async operations)

```java
// Tất cả API calls chạy trong Task để tránh block UI thread
// Pattern: Task → Thread → onSucceeded (FX thread)
Task<Result> task = new Task<>() { ... };
task.setOnSucceeded(ev -> updateUI(task.getValue()));
task.setOnFailed(ev -> showError(task.getException()));
new Thread(task).start();
```

### 4.4 Stack-based navigation

```java
// Thay cho React Router: stack push/pop
private final Stack<String> navHistory = new Stack<>();

void navigateTo(String page) {
    navHistory.push(page);
    contentArea.getChildren().clear();
    // switch(page) → create and show view
}

void navigateBack() {
    navHistory.pop();  // remove current
    String prev = navHistory.pop();  // get previous
    navigateTo(prev);  // re-push in navigateTo
}
```

---

## 5. Mapping React → Java (Cheatsheet)

| React concept | Java equivalent |
|---|---|
| `<div>` | `VBox`, `HBox`, `StackPane` |
| `<img src={url}>` | `ImageView` + `new Image(url)` |
| `<input>` | `TextField` |
| `<textarea>` | `TextArea` |
| `<button onClick={fn}>` | `Button` + `setOnAction(e -> fn())` |
| `<label>` | `Label` |
| `className="..."` | `setStyle("...")` |
| `style={{ color: 'red' }}` | `setStyle("-fx-text-fill: red;")` |
| `onClick={() => navigate('/path')}` | `setOnMouseClicked(e -> navigateTo("page"))` |
| `onMouseEnter/Leave` | `setOnMouseEntered/Exited` |
| `useState + setState` | Instance variable + mutate + re-render |
| `useEffect(() => fetch, [])` | Call in constructor hoặc createView() |
| `map(item => <Component>)` | `for (item : list) { container.getChildren().add(...) }` |
| `{condition && <div>}` | `node.setVisible(cond); node.setManaged(cond);` |
| `axios.get(url)` | `HttpClient.send(request, handler)` |
| `alert('message')` | `new Alert(AlertType.WARNING, message).showAndWait()` |
| `window.confirm()` | `new Alert(AlertType.CONFIRMATION, ...).showAndWait()` |
