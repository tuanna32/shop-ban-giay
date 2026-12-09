# Tài Liệu Phân Tích Nghiệp Vụ (BA) & Thiết Kế UI/UX (Backend + Frontend) – Nhóm 5

**Người phụ trách:** Võ Văn Nam (`PH72639`) – Main Developer / Designer / BA  
**Dự án:** Hệ thống Quản lý Cửa hàng Bán Giày (Spring Boot 3 REST API + SQL Server + Frontend độc lập HTML/CSS/JS & Thymeleaf/Bootstrap 5)

---

## 1. Mục tiêu Sản phẩm (Product Goal)
Xây dựng hệ thống quản lý cửa hàng bán giày theo kiến trúc tách biệt **Backend REST API (Spring Boot 3 + SQL Server)** và **Frontend SPA độc lập (`frontend/` – HTML5/CSS3/Vanilla JS + Bootstrap 5)** kèm giao diện Thymeleaf dự phòng, cho phép quản trị viên và nhân viên quản lý tập trung hãng giày, loại giày, sản phẩm đa biến thể (Size, Màu sắc, Tồn kho, Giá bán), lọc đa điều kiện và xử lý đơn hàng đồng bộ tồn kho theo phân quyền rõ ràng.

---

## 2. Ma trận Phân quyền (ADMIN vs STAFF) — Web MVC & REST API

| Chức năng | Web MVC | REST API (`/api/**`) | ADMIN | STAFF | Quy tắc kiểm soát |
| :--- | :--- | :--- | :---: | :---: | :--- |
| Đăng nhập / Đăng ký / Thông tin user | `/login`, `/register` | `POST /api/auth/login`, `/register`, `GET /me` | ✅ | ✅ | BCrypt + HTTP Basic Auth (API) / Session CSRF (Web) |
| Xem Dashboard KPI | `/dashboard` | `GET /api/dashboard/stats` | ✅ | ✅ | Tổng SP, Tồn kho, Đơn hàng, Doanh thu |
| Xem, tìm kiếm, lọc sản phẩm | `/products` | `GET /api/products`, `/filters`, `/{id}` | ✅ | ✅ | JPA Specification + Pageable |
| Thêm / Sửa / Xóa mềm Hãng, Danh mục, SP, Biến thể | `/brands/*`, `/categories/*`, `/products/*` | `POST/PUT/DELETE /api/brands`, `/categories`, `/products` | ✅ | ❌ (`403`) | Chặn URL + `@PreAuthorize("hasRole('ADMIN')")` + ẩn nút `.admin-only` |
| Xem, tạo đơn hàng & đổi trạng thái | `/orders` | `GET/POST /api/orders`, `PATCH /api/orders/{id}/status` | ✅ | ✅ | Kiểm tra & trừ/hoàn tồn kho `@Transactional` |
| Xóa mềm đơn hàng | `/orders/{id}/delete` | `DELETE /api/orders/{id}` | ✅ | ❌ (`403`) | Tự động hoàn tồn kho nếu đơn chưa hoàn thành/hủy |

---

## 3. Quy tắc Nghiệp vụ Cốt lõi (Business Rules)
1. **Xóa mềm (Soft Delete):** Tất cả bảng chính (`users`, `brands`, `categories`, `products`, `product_variants`, `orders`) sử dụng cột `is_deleted` để giữ toàn vẹn lịch sử hóa đơn.
2. **Ràng buộc dữ liệu:**
   - Mã SKU sản phẩm, tên Hãng, tên Danh mục không được trùng trong các bản ghi đang hoạt động.
   - Không cho xóa mềm Hãng hoặc Danh mục nếu vẫn còn sản phẩm đang bán thuộc Hãng/Danh mục đó.
   - Mỗi biến thể (`ProductVariant`) phân biệt theo cặp `(product_id, size, color)` đang hoạt động; tồn kho >= 0, giá bán > 0.
3. **Đồng bộ giá hiển thị & lọc nâng cao:**
   - Trường `products.min_price` tự động đồng bộ qua `syncMinPrice()` mỗi khi biến thể thay đổi, giúp sắp xếp `Pageable` chính xác trên SQL Server.
   - Bộ lọc đa điều kiện sử dụng `EXISTS` subquery trên `product_variants` để tránh nhân bản dòng khi phân trang.
4. **Quy tắc Đơn hàng & Tồn kho:**
   - Tự động gộp các dòng trùng biến thể khi tạo đơn; báo lỗi và rollback toàn bộ transaction nếu thiếu tồn kho.
   - Chuyển trạng thái đơn sang `CANCELLED` tự động hoàn trả lại số lượng tồn kho về `product_variants`.

---

## 4. Kiến trúc Frontend Độc lập (`frontend/`) & Giao diện UI/UX
- **Frontend SPA độc lập (`frontend/index.html`, `css/app.css`, `js/*.js`):**
  - Màn hình xác thực hỗ trợ chuyển tab Đăng nhập / Đăng ký Staff, nút điền nhanh tài khoản demo và cấu hình API Base URL (`http://localhost:8080/api`).
  - Layout quản trị hiện đại: Sidebar tối màu điều hướng 5 phân hệ (Tổng quan KPI, Sản phẩm & Kho giày, Hãng giày, Danh mục, Đơn hàng) + Topbar hiển thị badge vai trò (`ADMIN`/`STAFF`) + Toast thông báo phản hồi realtime.
  - Đầy đủ 6 Modal thao tác trực tiếp không cần tải lại trang: Thêm/Sửa sản phẩm, Chi tiết & CRUD Biến thể nội tuyến, CRUD Hãng, CRUD Danh mục, Tạo đơn hàng tạm tính realtime, Chi tiết & Đổi trạng thái đơn hàng.
- **Giao diện Web MVC dự phòng (`src/main/resources/templates/`):** Giữ nguyên toàn bộ 16 màn hình Thymeleaf + Bootstrap 5 (`fragments`, `auth`, `dashboard`, `products`, `brands`, `categories`, `orders`, `error`).
