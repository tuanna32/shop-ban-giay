# ShoeStore Frontend (Độc lập – HTML5 / CSS3 / Vanilla JS + Bootstrap 5)

Thư mục `frontend/` là ứng dụng **Frontend SPA độc lập** gọi trực tiếp tới **Spring Boot 3 REST API** (`http://localhost:8080/api/**`) qua chuẩn **CORS + HTTP Basic Auth**.

## 1. Cách chạy nhanh (Không cần cài Node.js / npm)
1. **Bước 1:** Khởi động Backend Spring Boot (`ShoeStoreApplication`) trên IntelliJ IDEA hoặc Maven tại cổng `8080` (đã kết nối SQL Server cổng `1433`, DB `shoe_store_db`).
2. **Bước 2:** Mở trực tiếp file `frontend/index.html` bằng trình duyệt Chrome/Edge *(hoặc chuột phải → Open with Live Server trong VS Code)*.
3. **Bước 3:** Nhấn nút điền nhanh tài khoản mẫu:
   - **ADMIN:** `admin` / `123456` *(toàn quyền Thêm / Sửa / Xóa mềm)*
   - **STAFF:** `staff` / `123456` *(xem sản phẩm, lọc, lập đơn hàng; bị chặn `403` với thao tác quản trị)*

## 2. Danh sách REST API được kết nối
| Nhóm | Endpoint | Phương thức | Quyền |
| :--- | :--- | :--- | :--- |
| Đăng nhập và xem phiên | `/api/auth/login`, `/api/auth/me` | `POST`, `GET` | Công khai / tài khoản đã đăng nhập |
| Đăng ký khách hàng | `/api/auth/register-user` | `POST` | Công khai |
| Tạo nhân viên | `/api/auth/register`, `/api/accounts/staff` | `POST` | ADMIN |
| Danh sách nhân viên | `/api/accounts/staff` | `GET` | ADMIN |
| Danh sách khách hàng | `/api/accounts/customers` | `GET` | ADMIN, STAFF |
| Tạo hoặc cập nhật khách hàng, cập nhật nhân viên | `/api/accounts/customers`, `/api/accounts/{staff\|customers}/{id}` | `POST`, `PUT` | ADMIN |
| Lịch sử đơn cá nhân | `/api/public/orders/mine` | `GET` | USER |
| Tổng quan | `/api/dashboard/stats` | `GET` | `ADMIN`, `STAFF` |
| Hãng giày | `/api/brands`, `/api/brands/{id}` | `GET`, `POST`, `PUT`, `DELETE` | Xem: All · Ghi: `ADMIN` |
| Danh mục | `/api/categories`, `/api/categories/{id}` | `GET`, `POST`, `PUT`, `DELETE` | Xem: All · Ghi: `ADMIN` |
| Sản phẩm & Biến thể | `/api/products`, `/api/products/filters`, `/api/products/{id}`, `/api/products/{id}/variants` | `GET`, `POST`, `PUT`, `DELETE` | Xem: All · Ghi: `ADMIN` |
| Đơn hàng | `/api/orders`, `/api/orders/{id}`, `/api/orders/{id}/status` | `GET`, `POST`, `PUT`, `PATCH`, `DELETE` | Tạo/Đổi TT: All · Xóa: `ADMIN` |

## 3. Phân công code Frontend Nhóm 5
- **Vũ Công Tùng (`PH63936` – PO + Dev):** `js/api.js`, `js/auth.js`, Backend `SecurityConfig` (CORS/API), `ApiExceptionHandler`, `AuthApiController`, `DashboardApiController`.
- **Nguyễn Minh Đức (`TH06556` – SM/QA + Dev):** `js/brands-categories.js`, Backend `BrandApiController`, `CategoryApiController`, kiểm thử API & Frontend (`TC-15` → `TC-18`).
- **Võ Văn Nam (`PH72639` – Main Dev + BA/UI):** `index.html`, `css/app.css`, `js/products.js`, `js/orders.js`, `js/app.js`, Backend `ProductApiController`, `OrderApiController`.
