# AI Visual Recipe Finder — Java Desktop

Ứng dụng desktop **tìm công thức nấu ăn bằng AI** từ ảnh nguyên liệu.  
Chuyển đổi từ phiên bản React (Node.js + Express) sang **Java 17 + JavaFX 21**.

## Yêu cầu hệ thống

| Thành phần | Phiên bản |
|---|---|
| Java JDK | 17+ |
| Apache Maven | 3.8+ |
| Kết nối Internet | Cần thiết (gọi Gemini API) |

## Cài đặt

```bash
# 1. Clone repository
git clone <repo-url>
cd ai-visual-recipe-finder-java

# 2. Cấu hình API Key
# Sửa file src/main/resources/config.properties
GEMINI_API_KEY=your_gemini_api_key_here

# 3. Build project
mvn clean compile

# 4. Chạy ứng dụng
mvn javafx:run
```

## Tính năng chính

| # | Tính năng | Mô tả |
|---|---|---|
| 1 | 📷 Upload ảnh nguyên liệu | Chọn ảnh từ máy tính (JPG, PNG, WEBP, max 5MB) |
| 2 | 🤖 AI nhận diện nguyên liệu | Gemini AI phân tích ảnh → liệt kê nguyên liệu |
| 3 | 🍽 Gợi ý công thức | AI đề xuất 2 công thức dựa trên nguyên liệu tìm thấy |
| 4 | ✨ Tạo ảnh AI | Imagen AI tạo ảnh minh họa cho công thức |
| 5 | 📚 Quản lý công thức (CRUD) | Thêm / sửa / xóa / xem chi tiết công thức |
| 6 | 📄 Phân trang | Hiển thị 5 công thức mỗi trang |
| 7 | 💾 SQLite Database | Lưu trữ cục bộ, tự động seed dữ liệu mẫu |

## Cấu trúc dự án

```
ai-visual-recipe-finder-java/
├── pom.xml                           # Maven config
├── README.md
├── docs/                             # Tài liệu tiếng Việt
├── src/main/
│   ├── java/
│   │   ├── module-info.java
│   │   └── com/recipefinder/
│   │       ├── RecipeFinderApp.java   # Entry point (App.jsx)
│   │       ├── model/
│   │       │   ├── Recipe.java
│   │       │   ├── Ingredient.java
│   │       │   └── RecipeIngredient.java
│   │       ├── db/
│   │       │   └── DatabaseManager.java  # SQLite (database.js)
│   │       ├── service/
│   │       │   └── GeminiService.java    # AI API (routes.js)
│   │       └── view/
│   │           ├── HomeView.java         # (HomePage.jsx)
│   │           ├── RecipesView.java      # (RecipesPage.jsx)
│   │           └── RecipeDetailView.java # (RecipeDetailPage.jsx)
│   └── resources/
│       └── config.properties         # API key (.env)
└── uploads/                          # Ảnh AI-generated
```

## Biến môi trường

| Biến | Mô tả | Bắt buộc |
|---|---|---|
| `GEMINI_API_KEY` | API key Google Gemini | ✅ |

Cấu hình trong `src/main/resources/config.properties`.

## Công nghệ sử dụng

- **Java 17** — ngôn ngữ chính
- **JavaFX 21.0.2** — giao diện desktop
- **SQLite JDBC 3.47.1.0** — cơ sở dữ liệu
- **Gson 2.11.0** — xử lý JSON
- **java.net.http.HttpClient** — gọi REST API
- **Gemini AI** — nhận diện nguyên liệu
- **Imagen AI** — tạo ảnh công thức
