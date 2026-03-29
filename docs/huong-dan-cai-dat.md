# Hướng Dẫn Cài Đặt — AI Visual Recipe Finder Java

> **Vai trò**: Kỹ Sư DevOps  
> **Thời gian**: 2026-03-28  

---

## 1. Yêu cầu tiên quyết

### Phần mềm bắt buộc

| Phần mềm | Phiên bản tối thiểu | Kiểm tra | Cài đặt |
|---|---|---|---|
| Java JDK | 17+ | `java -version` | [adoptium.net](https://adoptium.net) |
| Apache Maven | 3.8+ | `mvn -version` | [maven.apache.org](https://maven.apache.org) |

### API Key

| Key | Nguồn | Bắt buộc |
|---|---|---|
| `GEMINI_API_KEY` | [Google AI Studio](https://aistudio.google.com/apikey) | ✅ |

> **Lưu ý**: Không cần cài đặt Node.js hay bất kỳ web server nào (khác với phiên bản React).

---

## 2. Các bước cài đặt

### Bước 2.1 — Clone repository

```bash
git clone <repo-url>
cd ai-visual-recipe-finder-java
```

### Bước 2.2 — Cấu hình API Key

Mở file `src/main/resources/config.properties` và thay thế API key:

```properties
GEMINI_API_KEY=your_actual_gemini_api_key_here
```

### Bước 2.3 — Build project

```bash
mvn clean compile
```

Kết quả mong đợi:
```
[INFO] BUILD SUCCESS
```

### Bước 2.4 — Chạy ứng dụng

```bash
mvn javafx:run
```

Ứng dụng sẽ mở cửa sổ JavaFX với giao diện chính.

---

## 3. Cấu trúc thư mục sau build

```
ai-visual-recipe-finder-java/
├── pom.xml
├── README.md
├── recipes.db           ← SQLite database (tự tạo khi chạy lần đầu)
├── uploads/             ← Ảnh AI-generated (tự tạo khi cần)
├── target/              ← Maven build output
│   └── classes/
├── src/main/
│   ├── java/com/recipefinder/...
│   └── resources/config.properties
└── docs/
```

---

## 4. Bảng tham chiếu biến cấu hình

| Biến | File | Giá trị mặc định | Mô tả |
|---|---|---|---|
| `GEMINI_API_KEY` | `config.properties` | (trống) | API key Google Gemini cho nhận diện nguyên liệu và tạo ảnh |

---

## 5. Xử lý sự cố

### Lỗi "JavaFX runtime components are missing"

```bash
# Đảm bảo chạy qua Maven plugin (không chạy trực tiếp java -jar)
mvn javafx:run
```

### Lỗi "GEMINI_API_KEY is not configured"

```bash
# Kiểm tra file config.properties có đúng API key
cat src/main/resources/config.properties
```

### Lỗi build "tools not found"

```bash
# Kiểm tra JAVA_HOME
echo $JAVA_HOME
# Phải trỏ đến JDK 17+ (không phải JRE)
```

### Database bị lỗi

```bash
# Xóa file database và chạy lại (sẽ tự seed data mới)
rm recipes.db
mvn javafx:run
```

---

## 6. Khác biệt so với phiên bản React

| Aspect | React | Java |
|---|---|---|
| Cài đặt | `npm install` (frontend + backend) | `mvn compile` |
| Chạy | `npm run dev` (2 terminals) | `mvn javafx:run` (1 terminal) |
| API key | `.env` file in backend | `config.properties` in resources |
| Database | `recipes.db` in backend folder | `recipes.db` in project root |
| Ảnh upload | `uploads/` in backend + serve qua Express | `uploads/` in project root + load trực tiếp |
