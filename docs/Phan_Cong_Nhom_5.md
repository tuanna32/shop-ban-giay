# Bảng Phân Chia Công Việc & File Code (Backend + Frontend) – Nhóm 5

**Dự án:** Ứng dụng Quản lý Cửa hàng Bán Giày (ShoeStore Management)  
**Thời gian:** 02/11/2026 – 10/12/2026 (6 Tuần / 6 Sprint)  
**Nguyên tắc phân công:** Thực hành Agile Scrum theo chỉ đạo của Giảng viên (Thầy Sơn) — **cả 3 thành viên đều giữ vai trò Developer và viết code cả Backend + Frontend đẩy lên Git**; thành viên giữ vai trò PO / SM (QA) có khối lượng code ít hơn (mỗi người 25%) so với thành viên làm Main Developer (50%).

---

## 1. Tổng quan Vai trò & Tỷ lệ Khối lượng (Đồng bộ 26 Tasks · 68 giờ)

| STT | Họ và Tên | MSSV | Vai trò Scrum (Cả 3 là Developer) | Giờ Code | Tỷ lệ Code | Giờ Scrum / BA / QA | Tổng giờ |
| :---: | :--- | :---: | :--- | :---: | :---: | :---: | :---: |
| 1 | **Vũ Công Tùng** | `PH63936` | Product Owner (PO) + Developer *(ít code hơn)* | **11h** | **25.0%** | 8h | **19h** (27.9%) |
| 2 | **Nguyễn Minh Đức** | `TH06556` | Scrum Master (SM) / QA + Developer *(ít code hơn)* | **11h** | **25.0%** | 12h | **23h** (33.8%) |
| 3 | **Võ Văn Nam** | `PH72639` | Main Developer + Designer / BA *(code nhiều nhất)* | **22h** | **50.0%** | 4h | **26h** (38.2%) |
| **TỔNG** | **3 thành viên** | — | **Developer: Vũ Công Tùng, Nguyễn Minh Đức, Võ Văn Nam** | **44h** | **100%** | **24h** | **68h** (100%) |

---

## 2. Phân chia File Code Backend, Frontend & Nhánh Git (Không trùng file · 0% conflict)

| Thành viên | Nhánh Git | Backend Spring Boot & REST API | Frontend độc lập (`frontend/`) & UI | Tài liệu đẩy lên Git |
| :--- | :--- | :--- | :--- | :--- |
| **Vũ Công Tùng** | `feature/auth-security` | `pom.xml`, `application.properties`, `ShoeStoreApplication`, `BaseEntity`, `Role`, `User`, `RoleName`, `RoleRepository`, `UserRepository`, `security/*` (CORS + API chain), `DataInitializer`, `exception/*` (`ApiExceptionHandler`), `AuthService*`, `AuthController`, `AuthApiController`, `DashboardService*`, `DashboardController`, `DashboardApiController` | `frontend/js/api.js`, `frontend/js/auth.js` | `README.md`, `docs/Phan_Cong_Nhom_5.md`, review & merge nhánh `main` |
| **Nguyễn Minh Đức** | `feature/brand-category-qa` | `shoe_store_sqlserver.sql`, `Brand`, `Category`, `BrandRepository`, `CategoryRepository`, `BrandRequest`, `CategoryRequest`, `BrandService*`, `CategoryService*`, `BrandController`, `CategoryController`, `BrandApiController`, `CategoryApiController` | `frontend/js/brands-categories.js`, `templates/brands/*`, `templates/categories/*` | `docs/Test_Cases_Ket_Qua.md` |
| **Võ Văn Nam** | `feature/product-order-ui` | `Product`, `ProductVariant`, `Order`, `OrderDetail`, `OrderStatus`, `ProductRepository`, `ProductVariantRepository`, `OrderRepository`, `OrderDetailRepository`, `specification/*`, DTO Product/Order, `ProductService*`, `OrderService*`, `ProductController`, `ProductApiController`, `OrderController`, `OrderApiController` | `frontend/index.html`, `frontend/css/app.css`, `frontend/js/products.js`, `frontend/js/orders.js`, `frontend/js/app.js`, `frontend/README_FRONTEND.md`, `static/css/*`, `templates/fragments/*`, `auth/*`, `dashboard/*`, `products/*`, `orders/*`, `error/*` | `docs/Phan_Tich_Nghiep_Vu_BA.md` |
