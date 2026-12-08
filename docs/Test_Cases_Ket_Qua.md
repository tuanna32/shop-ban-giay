# Kịch Bản Kiểm Thử & Kết Quả QA (Test Cases – Backend & Frontend) – Nhóm 5

**Người phụ trách:** Nguyễn Minh Đức (`TH06556`) – Scrum Master / Tester / Developer  
**Môi trường kiểm thử:** Windows 11 · IntelliJ IDEA · JDK 26.0.1 · Spring Boot 3.3.5 · Microsoft SQL Server (cổng `1433`, DB `shoe_store_db`) · Frontend SPA (`frontend/index.html`) · Chrome

---

## 1. Bảng Danh sách 18 Test Cases Chi Tiết (TC-01 → TC-18)

| Mã TC | Nhóm chức năng | Kịch bản kiểm thử | Dữ liệu đầu vào | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :--- | :--- | :--- | :---: |
| **TC-01** | Xác thực (Auth) | Đăng nhập hợp lệ với tài khoản ADMIN | `admin` / `123456` | Chuyển tới Dashboard, hiện badge `ADMIN` và đủ nút Thêm/Sửa/Xóa | ✅ PASS |
| **TC-02** | Xác thực (Auth) | Đăng nhập sai mật khẩu | `admin` / `000000` | Giữ tại trang đăng nhập, hiện cảnh báo sai tài khoản/mật khẩu | ✅ PASS |
| **TC-03** | Phân quyền | STAFF truy cập chức năng quản trị của ADMIN | Login `staff` → `/products/new` hoặc `DELETE /api/products/1` | Hệ thống chặn quyền và trả về `403 Forbidden` | ✅ PASS |
| **TC-04** | Bảo mật | Đăng ký nhân viên mới & kiểm tra mã hóa BCrypt | Tạo tài khoản `staff02` qua `/register` hoặc `POST /api/auth/register` | Gán `ROLE_STAFF`, cột `password` trong SQL Server bắt đầu bằng `$2a$10$` | ✅ PASS |
| **TC-05** | CRUD Hãng/DM | Thêm, Sửa và chặn Xóa mềm Hãng đang có sản phẩm | Xóa mềm hãng `Nike` đang có giày | Báo lỗi nghiệp vụ không cho xóa khi còn sản phẩm liên kết | ✅ PASS |
| **TC-06** | CRUD Sản phẩm | Thêm sản phẩm mới + biến thể khởi tạo | SKU `NK-TEST-01`, Size `41`, Đen, tồn `10`, giá `2.500.000` | Lưu thành công vào `products` & `product_variants`, đồng bộ `min_price = 2500000` | ✅ PASS |
| **TC-07** | Validate | Thêm sản phẩm trùng mã SKU đang hoạt động | SKU `NK-AF1-001` | Từ chối lưu và hiển thị lỗi "Mã SKU đã tồn tại" | ✅ PASS |
| **TC-08** | Xóa mềm | Xóa mềm sản phẩm và kiểm tra dữ liệu DB | Xóa sản phẩm test `NK-TEST-01` | Ẩn khỏi danh sách, trong SQL Server `is_deleted = 1` (vẫn giữ lịch sử) | ✅ PASS |
| **TC-09** | Lọc nâng cao | Lọc đa điều kiện bằng `ProductSpecification` | Hãng `Nike` + Size `40` + Màu `Trắng` + Giá `2tr–3tr` | Trả đúng sản phẩm thỏa đồng thời mọi điều kiện, không bị nhân bản dòng | ✅ PASS |
| **TC-10** | Phân trang & API | Sắp xếp `Pageable` & test JSON API | Sắp xếp `Giá tăng dần`, `GET /api/products?sortBy=priceAsc` | Thứ tự tăng dần chính xác, giữ bộ lọc khi sang trang, API trả JSON hợp lệ | ✅ PASS |
| **TC-11** | Đơn hàng & Kho | Tạo đơn hợp lệ và kiểm tra trừ tồn kho | Mua 2 đôi `NK-AF1-40-WHT` (tồn 25) | Tạo đơn `PENDING`, tổng `5.300.000 đ`, tồn kho trong DB giảm còn `23` | ✅ PASS |
| **TC-12** | Đơn hàng & Kho | Đặt vượt số lượng tồn kho hiện có | Đặt 999 đôi cho biến thể còn 10 đôi | Báo lỗi nghiệp vụ thiếu tồn kho và rollback toàn bộ transaction | ✅ PASS |
| **TC-13** | Đơn hàng & Kho | Hủy đơn hàng và kiểm tra hoàn tồn kho | Đổi trạng thái đơn ở TC-11 sang `CANCELLED` | Trạng thái chuyển `Đã hủy`, tồn kho tự động cộng trả lại về `25` | ✅ PASS |
| **TC-14** | Đăng xuất | Đăng xuất và thử quay lại Dashboard | Bấm `Đăng xuất` → mở lại Dashboard | Hủy session / xóa token `localStorage`, điều hướng về màn hình Login | ✅ PASS |
| **TC-15** | Frontend & CORS | Mở `frontend/index.html` độc lập & đăng nhập qua REST API | Mở từ `file://` hoặc Live Server → `POST /api/auth/login` (`admin`) | CORS hoạt động, không lỗi cross-origin, tải đủ 4 thẻ KPI từ `/api/dashboard/stats` | ✅ PASS |
| **TC-16** | Frontend & Phân quyền | Đăng nhập tài khoản `staff` trên `frontend/index.html` | `staff` / `123456` | Tự động ẩn toàn bộ nút `.admin-only`, vẫn lọc sản phẩm & tạo đơn hàng bình thường | ✅ PASS |
| **TC-17** | Frontend & Biến thể | Quản lý biến thể nội tuyến qua Modal trên Frontend | Mở Chi tiết SP → Thêm/Sửa/Xóa biến thể (`POST/PUT/DELETE /api/products/.../variants`) | Cập nhật bảng biến thể và `min_price` realtime không cần tải lại trang | ✅ PASS |
| **TC-18** | Frontend & Đơn hàng | Tạo đơn nhiều dòng + tạm tính realtime + hủy đơn hoàn kho trên Frontend | Chọn 2 biến thể trong Modal Tạo đơn → lưu → đổi trạng thái `CANCELLED` | Tạm tính tổng tiền chính xác realtime, gọi `POST /api/orders` trừ kho và `PATCH /status` hoàn kho chuẩn | ✅ PASS |

---

## 2. Các vấn đề môi trường đã phát hiện & xử lý trong quá trình kiểm thử
1. **Chuyển đổi CSDL sang SQL Server cổng `1433`:** Chuyển từ `mysql-connector-j` sang `mssql-jdbc`, chuẩn hóa script `shoe_store_sqlserver.sql` với kiểu `NVARCHAR` hỗ trợ đầy đủ tiếng Việt.
2. **Tương thích Lombok trên JDK 26:** Nâng cấp `lombok.version` lên `1.18.48` ở cả dependency và `maven-compiler-plugin` → khắc phục dứt điểm lỗi `TypeTag :: UNKNOWN`, ứng dụng build & khởi động thành công 100%.
3. **Cấu hình Dual SecurityFilterChain & CORS cho Frontend độc lập:** Tách `@Order(1)` stateless REST API (`/api/**`) dùng CORS + HTTP Basic Auth (trả JSON `401/403` thay vì popup trình duyệt) và `@Order(2)` Web MVC Thymeleaf (giữ nguyên CSRF + Form Login).
