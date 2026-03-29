# Kế Hoạch Dự Án — AI Visual Recipe Finder Java

> **Vai trò**: Quản Lý Dự Án  
> **Thời gian**: 2026-03-28  

---

## Tổng quan

Chuyển đổi ứng dụng **AI Visual Recipe Finder** từ React (web) sang Java (desktop).

| Field | Value |
|---|---|
| Phiên bản | 1.0.0 |
| Trạng thái | ✅ Hoàn thành |
| Sprint | 1 |
| Tổng tính năng | 10 |
| Hoàn thành | 10/10 (100%) |

---

## Phân tích tính năng theo mức ưu tiên

### P0 — Bắt buộc (Critical)

| ID | Tính năng | Trạng thái |
|---|---|---|
| F01 | Upload ảnh nguyên liệu | ✅ Done |
| F02 | AI nhận diện nguyên liệu (Gemini) | ✅ Done |
| F03 | Hiển thị danh sách nguyên liệu | ✅ Done |
| F04 | Gợi ý công thức (recipe cards) | ✅ Done |
| F05 | Xem chi tiết công thức | ✅ Done |
| F09 | SQLite database + seed data | ✅ Done |
| F10 | Navigation (scene switching) | ✅ Done |

### P1 — Quan trọng (Important)

| ID | Tính năng | Trạng thái |
|---|---|---|
| F06 | Quản lý công thức (CRUD) | ✅ Done |
| F07 | Phân trang (5/page) | ✅ Done |
| F08 | Tạo ảnh AI (Imagen) | ✅ Done |

---

## Đồ thị phụ thuộc

```mermaid
graph LR
    F09[SQLite DB] --> F06[CRUD]
    F10[Navigation] --> F01[Upload]
    F01 --> F02[Gemini AI]
    F02 --> F03[Ingredients List]
    F02 --> F04[Recipe Cards]
    F04 --> F05[Detail View]
    F06 --> F07[Pagination]
    F06 --> F08[Imagen AI]
```

---

## Đánh giá rủi ro

| ID | Rủi ro | Xác suất | Tác động | Giảm thiểu |
|---|---|---|---|---|
| R01 | Gemini API rate limiting | Trung bình | Trung bình | Retry logic + error message |
| R02 | Imagen API không khả dụng | Thấp | Thấp | Fallback placeholder image |
| R03 | Large image upload gây OOM | Thấp | Cao | File size validation (max 5MB) |

---

## Kết luận

Tất cả 10 tính năng (7 P0 + 3 P1) đã được triển khai thành công trong Sprint 1.
Ứng dụng build thành công và sẵn sàng sử dụng.
