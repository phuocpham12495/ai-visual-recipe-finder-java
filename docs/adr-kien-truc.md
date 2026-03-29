# Bản Ghi Quyết Định Kiến Trúc (ADR) — AI Visual Recipe Finder Java

> **Vai trò**: Kiểm Toán Kiến Trúc  
> **Thời gian**: 2026-03-28  

---

## ADR-001: Chọn mẫu thiết kế MVC

### Bối cảnh
Chuyển đổi ứng dụng React (component-based) sang Java desktop. Cần chọn mẫu thiết kế phù hợp.

### Quyết định
Sử dụng **MVC (Model-View-Controller)** biến thể:
- **Model**: `Recipe`, `Ingredient`, `RecipeIngredient` (POJOs)
- **View**: `HomeView`, `RecipesView`, `RecipeDetailView` (JavaFX UI)
- **Controller**: Logic nhúng trong View + `DatabaseManager` + `GeminiService`

### Lý do
- MVC là mẫu thiết kế quen thuộc nhất cho JavaFX
- Đơn giản cho ứng dụng kích thước vừa (không cần MVVM overhead)
- View chứa event handlers tương tự React components chứa state + handlers

### Đánh đổi
| Ưu điểm | Nhược điểm |
|---|---|
| Đơn giản, dễ hiểu | View có thể chứa quá nhiều logic |
| Tương đồng với React components | Khó test riêng UI logic |
| Nhanh để implement | Tight coupling giữa View và DB |

---

## ADR-002: Chọn SQLite JDBC thay cho ORM

### Bối cảnh
React dùng `better-sqlite3` (raw SQL). Java có nhiều lựa chọn: raw JDBC, JPA/Hibernate, JOOQ.

### Quyết định
Sử dụng **raw JDBC** qua `sqlite-jdbc` driver.

### Lý do
- Giữ nguyên schema và queries từ React version
- Không cần overhead của ORM cho 3 bảng đơn giản
- Ứng dụng nhỏ, số lượng queries ít

### Dependencies
| Dependency | Version | Kích thước |
|---|---|---|
| `org.xerial:sqlite-jdbc` | 3.47.1.0 | ~12MB |

---

## ADR-003: Gemini REST API thay cho Node SDK

### Bối cảnh
React dùng `@google/genai` (Node SDK). Java không có SDK chính thức tương đương nhẹ.

### Quyết định
Gọi **Gemini REST API trực tiếp** qua `java.net.http.HttpClient`.

### Lý do
- `HttpClient` có sẵn từ Java 11 (không cần thêm dependency)
- REST API đơn giản: chỉ cần 2 endpoints (generateContent, predict)
- Tránh dependency nặng (Google Cloud SDK)

### API endpoints sử dụng
| Endpoint | Chức năng |
|---|---|
| `POST /models/gemini-2.5-flash:generateContent` | Nhận diện nguyên liệu từ ảnh |
| `POST /models/imagen-4.0-fast-generate-001:predict` | Tạo ảnh công thức |

---

## ADR-004: Chọn Gson thay cho Jackson

### Bối cảnh
Cần parse JSON cho Gemini API request/response.

### Quyết định
Sử dụng **Gson** (Google).

### Lý do
- Nhẹ hơn Jackson (~240KB vs ~1.7MB)
- API đơn giản cho use case này (chỉ parse, không cần data binding phức tạp)
- `JsonParser` + `JsonObject` phù hợp cho dynamic JSON (AI responses không có schema cố định)

---

## ADR-005: Navigation bằng Stack thay cho Router

### Bối cảnh
React dùng React Router với URL-based routing (`/`, `/recipes`, `/recipes/:id`).

### Quyết định
Sử dụng **Stack-based navigation** trong `RecipeFinderApp`:
- `navigateTo("home")`, `navigateTo("recipes")`, `navigateTo("recipe:ID")`
- `navigateBack()` pop from stack

### Lý do
- Desktop app không cần URL routing
- Stack cho phép "Back" navigation tự nhiên
- Đơn giản, không cần thêm library

---

## ADR-006: JavaFX inline styles thay cho CSS file

### Bối cảnh
React dùng `index.css` với CSS variables. JavaFX hỗ trợ cả CSS file và inline styles.

### Quyết định
Sử dụng **inline styles** (`setStyle()`) kết hợp với hover event handlers.

### Lý do
- Dễ port 1:1 từ React inline styles và CSS classes
- Hover effects cần dynamic style changes (khó làm với CSS-only trong JavaFX)
- Color palette được hard-code trực tiếp (giống CSS variables)

### Color palette giữ nguyên
| Variable | Value | Sử dụng |
|---|---|---|
| primary | `#FF6B6B` | Buttons, title, badges |
| primary-hover | `#ff5252` | Button hover |
| secondary | `#4ECDC4` | Ingredient tags |
| bg-color | `#F7F9FC` | Background |
| card-bg | `#FFFFFF` | Cards |
| text-main | `#2D3436` | Main text |
| text-light | `#636E72` | Secondary text |
| border-color | `#DFE6E9` | Borders |

---

## ADR-007: Singleton pattern cho DatabaseManager

### Bối cảnh
Cần quản lý một SQLite connection duy nhất xuyên suốt ứng dụng.

### Quyết định
Sử dụng **Singleton** pattern với `synchronized` getInstance().

### Lý do
- SQLite chỉ hỗ trợ single-writer
- Tránh connection leak
- Đơn giản cho desktop app (single-user)
