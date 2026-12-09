# Nhóm 5 - Hệ thống Quản lý Cửa hàng Bán Giày (ShoeStore Management)

Dự án xây dựng phần mềm **Quản lý cửa hàng bán giày** áp dụng quy trình **Agile Scrum** kết hợp **Spring Boot 3 + Spring Data JPA + Spring Security + Microsoft SQL Server**, hỗ trợ song song **2 giao diện**:
- **Frontend độc lập (`frontend/`):** HTML5 + CSS3 + Vanilla JavaScript + Bootstrap 5 SPA kết nối REST API (`/api/**`, CORS + HTTP Basic Auth).
- **Web MVC tích hợp (`src/main/resources/templates/`):** Thymeleaf + Bootstrap 5 chạy trực tiếp trên `http://localhost:8080/login`.

## 1. Thành viên Nhóm 5 & Phân công Công việc (Cả nhóm cùng viết code Backend + Frontend)

| STT | Họ và Tên | MSSV | Vai trò Scrum | Giờ Code | Tỷ lệ Code | Tổng giờ | Nhánh Git |
| :---: | :--- | :---: | :--- | :---: | :---: | :---: | :--- |
| 1 | **Vũ Công Tùng** | `PH63936` | Product Owner (PO) + Developer *(ít code hơn)* | **11h** | **25%** | **19h** (28%) | `feature/auth-security` |
| 2 | **Nguyễn Minh Đức** | `TH06556` | Scrum Master (SM) / QA + Developer *(ít code hơn)* | **11h** | **25%** | **23h** (34%) | `feature/brand-category-qa` |
| 3 | **Võ Văn Nam** | `PH72639` | Main Developer + Designer / BA *(code nhiều nhất)* | **22h** | **50%** | **26h** (38%) | `feature/product-order-ui` |
| **TỔNG** | **3 thành viên** | — | **Developer: Vũ Công Tùng, Nguyễn Minh Đức, Võ Văn Nam** | **44h** | **100%** | **68h** (100%) | `main` + 3 nhánh |

### Tài liệu dự án trong Repository (`docs/` & `frontend/`)
- Hướng dẫn chạy Frontend độc lập: [frontend/README_FRONTEND.md](frontend/README_FRONTEND.md)
- Bảng phân chia công việc & file code chi tiết: [docs/Phan_Cong_Nhom_5.md](docs/Phan_Cong_Nhom_5.md)
- Tài liệu Phân tích nghiệp vụ (BA) & UI/UX: [docs/Phan_Tich_Nghiep_Vu_BA.md](docs/Phan_Tich_Nghiep_Vu_BA.md)
- Kịch bản & Kết quả Kiểm thử (QA): [docs/Test_Cases_Ket_Qua.md](docs/Test_Cases_Ket_Qua.md)

## 2. Công nghệ sử dụng (Tech Stack)

- **Backend & REST API:** Java 17+ (chạy chuẩn trên JDK 26 + Lombok `1.18.48`), Spring Boot 3.3.5, Spring Data JPA (Hibernate 6), Spring Security 6 (BCrypt + CORS + HTTP Basic Auth `/api/**`), Bean Validation.
- **Database:** Microsoft SQL Server (cổng `1433`, DB `shoe_store_db`, driver `mssql-jdbc`).
- **Frontend độc lập (`frontend/`):** HTML5 + CSS3 + Vanilla JavaScript (Fetch API) + Bootstrap 5.3 + Bootstrap Icons — không cần cài Node.js/npm.
- **Web MVC tích hợp:** Thymeleaf + Thymeleaf Spring Security 6 Extras + Bootstrap 5.3.

## 3. Tính năng chính

- **Thiết kế 9 bảng chuẩn hóa + xóa mềm (`is_deleted`):** `roles`, `users`, `user_roles`, `brands`, `categories`, `products`, `product_variants`, `orders`, `order_details`.
- **Phân quyền & Bảo mật (`Spring Security + BCrypt`):** Hỗ trợ cả Form Login (`/login`) lẫn REST API (`/api/auth/login`, `/api/auth/register`, `/api/auth/me`); phân quyền **ADMIN**, **STAFF** và **USER** theo nghiệp vụ bên dưới.
- **Full CRUD & Biến thể (Web + REST API):** Quản lý Hãng (`/api/brands`), Danh mục (`/api/categories`), Sản phẩm & Biến thể (`/api/products`, `/api/products/{id}/variants`).
- **Tìm kiếm & Lọc nâng cao (`JPA Specification`) + Phân trang (`Pageable`):** Tìm theo tên/SKU; lọc đồng thời 7 tiêu chí; sắp xếp mới nhất / giá tăng / giá giảm / tên A–Z.
- **Quản lý Đơn hàng & Tồn kho tự động (`/api/orders`):** Tự động kiểm tra & trừ tồn kho khi tạo đơn, tự động hoàn kho khi hủy đơn (`@Transactional`).

## 4. Hướng dẫn chạy cả Backend & Frontend độc lập

1. **Tạo Database trên SQL Server (SSMS):** Mở file `shoe_store_sqlserver.sql` → bấm **`F5` (Execute)**.
2. **Cấu hình kết nối:** Kiểm tra `src/main/resources/application.properties` (`username` / `password` của SQL Server cổng `1433`).
3. **Chạy Backend trên IntelliJ IDEA:** Mở `pom.xml` dạng Maven Project → Reload Maven → bật Annotation Processing → Run `com.shoestore.ShoeStoreApplication` (chạy ở `http://localhost:8080`).
4. **Chạy Frontend độc lập:** Mở trực tiếp file **`frontend/index.html`** bằng Chrome/Edge (hoặc Open with Live Server trong VS Code) → chọn nút điền nhanh `admin / 123456` hoặc `staff / 123456` và đăng nhập!
5. *(Tùy chọn)* Truy cập giao diện Thymeleaf tích hợp tại **http://localhost:8080/login**.

## Nhân viên và khách hàng

| Vai trò | Quyền |
| --- | --- |
| ADMIN | Xem, tìm, lọc, tạo và cập nhật tài khoản nhân viên/khách hàng. Có thể khóa, mở khóa và đặt lại mật khẩu qua biểu mẫu chỉnh sửa. Xóa tài khoản sẽ chặn đăng nhập và giữ lại lịch sử đơn. |
| STAFF | Tra cứu danh sách khách hàng và xử lý đơn theo quyền nhân viên hiện có. |
| USER | Tự đăng ký, đăng nhập cửa hàng, mua hàng và xem lịch sử đơn của tài khoản mình. |

Mở **Nhân viên** hoặc **Khách hàng** ở thanh điều hướng trang quản lý. Trên cửa hàng, biểu tượng hóa đơn mở **Đơn hàng của tôi**. Lịch sử lấy theo tài khoản ghi trên đơn lúc đặt. Đơn cũ thiếu người tạo và đơn do nhân viên nhập không xuất hiện trong lịch sử này.

Chạy `mvn test` để kiểm tra hồi quy, phân quyền, biểu mẫu Thymeleaf và các luồng tích hợp trên H2.
### Dữ liệu mẫu cho danh sách tài khoản

Trong IntelliJ, mở cấu hình chạy `ShoeStoreApplication`, thêm `--shoestore.demo.accounts=true` vào **Program arguments** và chạy lại. Với Maven có thể dùng `mvn spring-boot:run "-Dspring-boot.run.arguments=--shoestore.demo.accounts=true"`.

Chế độ demo thêm tối đa 16 nhân viên và 28 khách hàng giả lập vào cơ sở dữ liệu đã cấu hình, đủ để kiểm tra phân trang 12 dòng. Tìm `demo_staff_` hoặc `demo_customer_` để xem riêng dữ liệu mẫu. Mật khẩu của các tài khoản này được sinh ngẫu nhiên. Hãy đặt lại mật khẩu qua màn hình quản lý nếu cần kiểm thử đăng nhập. Khởi động lại giữ nguyên tài khoản đã sửa hoặc đã xóa. Tắt chế độ demo bằng cách bỏ tham số chạy.
