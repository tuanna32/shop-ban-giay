# Báo cáo 100 ca kiểm thử ShoeStore

Ngày thực hiện **10/12/2026 (UTC+7)**.

Kho GitHub [tuanna32/shop-ban-giay](https://github.com/tuanna32/shop-ban-giay). Nhánh [feature/staff-customer-management](https://github.com/tuanna32/shop-ban-giay/tree/feature/staff-customer-management). Phiên bản ứng dụng được kiểm thử [d576bb6](https://github.com/tuanna32/shop-ban-giay/commit/d576bb63664eaa1f97d3d4ba36c69cbe756baa1f).

| Hình thức | Số ca trong báo cáo | Đạt | Không đạt |
|---|---:|---:|---:|
| Thủ công trên giao diện | 15 | 15 | 0 |
| Unit test và Bean Validation | 63 | 63 | 0 |
| Tích hợp Spring Boot + H2 | 7 | 7 | 0 |
| Kiểm thử kiểm soát bảo mật (pentest phòng thủ) | 15 | 15 | 0 |
| **Tổng** | **100** | **100** | **0** |

Báo cáo chọn 85 ca tự động trong lần chạy toàn bộ **115/115 ca JUnit** và ghép với **15 ca thủ công**. 30 ca tự động còn lại thuộc lần chạy hồi quy đầy đủ và nằm ngoài bộ 100 ca trình bày bên dưới.

Môi trường gồm Java 17, Maven, JUnit 5, Spring MockMvc và H2 chế độ tương thích SQL Server. Ca giao diện chạy trên trình duyệt với ứng dụng cục bộ và dữ liệu giả lập. Nhóm pentest phòng thủ xác minh các kiểm soát xác thực, phân quyền, CSRF và trường dữ liệu nhạy cảm trên ứng dụng thử nghiệm. Môi trường SQL Server thực tế, kiểm thử tải và đánh giá bảo mật hệ thống triển khai nằm ngoài lần chạy này.

## Thủ công trên trình duyệt

| Mã | Ca kiểm thử | Thao tác | Kỳ vọng | Quan sát thực tế | Kết quả |
|---|---|---|---|---|---|
| MAN-01 | Khách chưa đăng nhập | Mở /shop trong phiên chưa đăng nhập. | Chuyển đến biểu mẫu đăng nhập. | URL kết thúc bằng /login và có biểu mẫu đăng nhập. | Đạt |
| MAN-02 | Quản trị viên trở về trang đã yêu cầu | Mở /accounts/customers khi chưa đăng nhập, sau đó đăng nhập bằng ADMIN mẫu. | Mở lại danh sách khách hàng. | URL /accounts/customers?continue, tiêu đề Khách hàng. | Đạt |
| MAN-03 | Thống kê khách hàng | Đọc ba thẻ thống kê với bộ dữ liệu H2 và chế độ demo. | Tổng bằng số hoạt động cộng số khóa. | 29 tất cả, 23 đang hoạt động, 6 đã khóa. | Đạt |
| MAN-04 | Sang trang khách hàng kế tiếp | Từ trang đầu, bấm Sau. | Hiển thị dòng 13–24 trên trang 2. | Hiển thị 13–24 / 29. | Đạt |
| MAN-05 | Quay về trang khách hàng trước | Từ trang 2, bấm Trước. | Quay lại dòng 1–12. | Hiển thị 1–12 / 29. | Đạt |
| MAN-06 | Tìm tên đăng nhập chính xác | Tìm demo_customer_07. | Chỉ có tài khoản tương ứng. | Hiển thị 1–1 / 1, có @demo_customer_07. | Đạt |
| MAN-07 | Xóa bộ lọc đang áp dụng | Bấm Bỏ lọc sau khi tìm. | Danh sách và phân trang về trạng thái ban đầu. | Hiển thị 1–12 / 29. | Đạt |
| MAN-08 | Lọc khách hàng đã khóa | Bấm thẻ Đã khóa. | Mọi dòng trả về đều đã khóa. | 6 kết quả, đủ 6 nhãn Đã khóa. | Đạt |
| MAN-09 | Phân trang nhân viên | Mở Nhân viên từ thanh điều hướng. | 16 nhân viên demo hiển thị qua hai trang. | Nhãn Trang 1 / 2. | Đạt |
| MAN-10 | Tạo nhân viên | Điền biểu mẫu Thêm tài khoản cho qa_report_staff bằng dữ liệu giả, rồi lưu. | Thông báo thành công và có tài khoản mới hoạt động. | Thông báo Đã tạo tài khoản. và dòng @qa_report_staff. | Đạt |
| MAN-11 | Sửa tên nhân viên | Mở Sửa của qa_report_staff, đổi họ tên thành Nhân viên QA đã cập nhật rồi lưu. | Tên mới xuất hiện trong danh sách. | Thông báo Đã cập nhật tài khoản. và dòng có tên mới. | Đạt |
| MAN-12 | Hủy xác nhận xóa | Mở Xóa của qa_report_staff, đối chiếu tên đăng nhập và bấm Hủy. | Quay lại danh sách, tài khoản vẫn còn. | Trang xác nhận hiện đúng @qa_report_staff. Sau khi hủy, dòng vẫn hiển thị. | Đạt |
| MAN-13 | Khách đăng nhập vào Shop | Đăng xuất quản trị viên rồi đăng nhập lại bằng USER mẫu. | Chuyển vào Shop. | URL /shop, hiện banner Tìm đôi giày. | Đạt |
| MAN-14 | Lịch sử đơn của khách chưa mua hàng | Tại Shop, bấm Đơn hàng của tôi bằng USER mẫu. | Hiện trạng thái chưa có đơn. | Thấy thông báo Bạn chưa có đơn hàng. | Đạt |
| MAN-15 | Khách vào trang quản lý | Với phiên USER, mở /dashboard. | Hiện thông báo từ chối truy cập. | Giao diện hiển thị 403 - Không có quyền truy cập. | Đạt |

## Unit test và kiểm tra validation

Chạy từng phương thức JUnit với đối tượng kiểm thử và dữ liệu được dựng trong lớp tương ứng. Cột kỳ vọng tóm tắt điều kiện do phương thức kiểm tra. Kết quả và thời gian lấy từ tệp XML Surefire của lần chạy trên bản d576bb6.

| Mã | Điều kiện kỳ vọng | Bằng chứng JUnit | Kết quả thực tế |
|---|---|---|---|
| UNIT-01 | Đăng ký nhân viên mới hợp lệ gán ROLE_STAFF, trim chuỗi và mã hóa mật khẩu | `AuthServiceImplTest#registerStaff_valid_assignsRoleStaffAndEncodesPassword` | PASS · 0.014 s |
| UNIT-02 | Tự động khởi tạo ROLE_STAFF khi chưa tồn tại trong DB | `AuthServiceImplTest#registerStaff_missingRole_createsStaffRoleAutomatically` | PASS · 0.023 s |
| UNIT-03 | Đăng ký với số điện thoại null không gây NullPointerException | `AuthServiceImplTest#registerStaff_nullPhone_handlesSafelyWithoutNpe` | PASS · 0.011 s |
| UNIT-04 | Đăng ký thất bại khi mật khẩu xác nhận không khớp | `AuthServiceImplTest#registerStaff_passwordMismatch_throwsBusinessException` | PASS · 0.017 s |
| UNIT-05 | Đăng ký thất bại khi trùng tên đăng nhập | `AuthServiceImplTest#registerStaff_duplicateUsername_throwsBusinessException` | PASS · 0.013 s |
| UNIT-06 | Đăng ký thất bại khi trùng địa chỉ email | `AuthServiceImplTest#registerStaff_duplicateEmail_throwsBusinessException` | PASS · 0.006 s |
| UNIT-07 | CustomUserDetails ánh xạ đúng quyền ROLE_ADMIN cho tài khoản hoạt động | `AuthServiceImplTest#customUserDetails_activeAdmin_isEnabledWithAdminAuthority` | PASS · 0.019 s |
| UNIT-08 | CustomUserDetails vô hiệu hóa đăng nhập nếu user bị xóa mềm (isDeleted=true) | `AuthServiceImplTest#customUserDetails_softDeletedUser_isDisabled` | PASS · 0.009 s |
| UNIT-09 | CustomUserDetails vô hiệu hóa đăng nhập nếu tài khoản bị khóa (enabled=false) | `AuthServiceImplTest#customUserDetails_lockedUser_isDisabled` | PASS · 0.782 s |
| UNIT-10 | CustomUserDetailsService tải thành công người dùng đang hoạt động | `AuthServiceImplTest#customUserDetailsService_existingUser_loadsSuccessfully` | PASS · 0.019 s |
| UNIT-11 | CustomUserDetailsService ném UsernameNotFoundException khi không tìm thấy user | `AuthServiceImplTest#customUserDetailsService_unknownUser_throwsUsernameNotFound` | PASS · 0.041 s |
| UNIT-12 | Kiểm chứng bảo mật BCrypt tạo salt ngẫu nhiên và không lưu mật khẩu dạng rõ | `AuthServiceImplTest#bcryptEncoder_saltedHashesDifferAndMatchPlaintext` | PASS · 0.950 s |
| UNIT-13 | Tìm tất cả hãng giày không có từ khóa | `BrandServiceImplTest#findAll_noKeyword_queriesActiveBrands` | PASS · 0.006 s |
| UNIT-14 | Tìm kiếm hãng giày theo từ khóa có cắt khoảng trắng thừa | `BrandServiceImplTest#findAll_withKeyword_trimsAndSearchesCaseInsensitive` | PASS · 0.003 s |
| UNIT-15 | Lấy danh sách hãng đang hoạt động theo thứ tự tên tăng dần | `BrandServiceImplTest#findAllActive_returnsOrderedBrands` | PASS · 0.002 s |
| UNIT-16 | Lấy chi tiết hãng theo ID hợp lệ | `BrandServiceImplTest#findById_exists_returnsBrand` | PASS · 0.007 s |
| UNIT-17 | Lấy chi tiết hãng không tồn tại ném ResourceNotFoundException | `BrandServiceImplTest#findById_missing_throwsResourceNotFound` | PASS · 0.640 s |
| UNIT-18 | Tạo mới hãng giày hợp lệ có trim tên | `BrandServiceImplTest#create_valid_savesBrand` | PASS · 0.010 s |
| UNIT-19 | Lấy danh sách danh mục phân trang khi từ khóa rỗng | `CategoryServiceImplTest#findAll_blankKeyword_callsFindByIsDeletedFalse` | PASS · 0.009 s |
| UNIT-20 | Tìm kiếm danh mục theo từ khóa chính xác | `CategoryServiceImplTest#findAll_withKeyword_searchesByName` | PASS · 0.001 s |
| UNIT-21 | Lấy tất cả danh mục hoạt động sắp xếp theo tên | `CategoryServiceImplTest#findAllActive_returnsActiveList` | PASS · 0.004 s |
| UNIT-22 | Tìm danh mục theo ID tồn tại | `CategoryServiceImplTest#findById_exists_returnsCategory` | PASS · 0.005 s |
| UNIT-23 | Tìm danh mục theo ID không tồn tại ném ResourceNotFoundException | `CategoryServiceImplTest#findById_missing_throwsNotFound` | PASS · 0.005 s |
| UNIT-24 | Tạo danh mục mới hợp lệ | `CategoryServiceImplTest#create_valid_savesCategory` | PASS · 0.005 s |
| UNIT-25 | searchAndFilter với filter=null không gây NullPointerException, mặc định page=0 size=8 | `ProductServiceImplTest#searchAndFilter_nullFilter_usesSafeDefaults` | PASS · 0.006 s |
| UNIT-26 | Chống DoS phân trang: pageSize > 50 bị giới hạn về 50 và page âm về 0 | `ProductServiceImplTest#searchAndFilter_extremePaging_clampsPageAndSize` | PASS · 0.003 s |
| UNIT-27 | Sắp xếp sản phẩm theo giá tăng dần (priceAsc) | `ProductServiceImplTest#searchAndFilter_sortPriceAsc_usesMinPriceAsc` | PASS · 0.004 s |
| UNIT-28 | Sắp xếp sản phẩm theo giá giảm dần (priceDesc) | `ProductServiceImplTest#searchAndFilter_sortPriceDesc_usesMinPriceDesc` | PASS · 0.007 s |
| UNIT-29 | Sắp xếp sản phẩm theo tên A-Z (nameAsc) và xử lý giá trị sort lạ an toàn | `ProductServiceImplTest#searchAndFilter_sortNameAscAndUnknown_resolvesSafely` | PASS · 0.015 s |
| UNIT-30 | Tổng hợp minPrice, maxPrice, totalStock, sizes và colors chính xác từ biến thể | `ProductServiceImplTest#searchAndFilter_aggregatesVariantStatsCorrectly` | PASS · 0.012 s |
| UNIT-31 | getDetail loại bỏ biến thể đã xóa mềm và chỉ tính tổng tồn biến thể hoạt động | `ProductServiceImplTest#getDetail_excludesSoftDeletedVariants` | PASS · 0.010 s |
| UNIT-32 | getDetail ném ResourceNotFoundException nếu ID không tồn tại | `ProductServiceImplTest#getDetail_missing_throwsResourceNotFound` | PASS · 0.006 s |
| UNIT-33 | Tạo sản phẩm chuẩn hóa SKU in hoa và tạo biến thể khởi tạo đồng bộ minPrice | `ProductServiceImplTest#create_withInitialVariant_normalizesSkuAndSyncsMinPrice` | PASS · 0.006 s |
| UNIT-34 | Chặn tạo sản phẩm khi trùng mã SKU đang hoạt động | `ProductServiceImplTest#create_duplicateSku_throwsBusinessException` | PASS · 0.004 s |
| UNIT-35 | Tạo sản phẩm thất bại khi Brand không tồn tại | `ProductServiceImplTest#create_missingBrand_throwsResourceNotFound` | PASS · 0.005 s |
| UNIT-36 | Tạo sản phẩm thất bại khi Category không tồn tại | `ProductServiceImplTest#create_missingCategory_throwsResourceNotFound` | PASS · 0.004 s |
| UNIT-37 | Tạo đơn hàng hợp lệ trừ đúng tồn kho, tính đúng tổng tiền và sinh mã ORD- | `OrderServiceImplTest#create_validOrder_deductsStockAndCalculatesTotal` | PASS · 0.005 s |
| UNIT-38 | Tự động gộp các dòng trùng biến thể khi tạo đơn hàng | `OrderServiceImplTest#create_duplicateVariantLines_mergesQuantitiesAccurately` | PASS · 0.011 s |
| UNIT-39 | Chặn tạo đơn khi danh sách items bị null (chống NullPointerException) | `OrderServiceImplTest#create_nullItems_throwsBusinessException` | PASS · 0.006 s |
| UNIT-40 | Chặn tạo đơn khi danh sách items rỗng | `OrderServiceImplTest#create_emptyItems_throwsBusinessException` | PASS · 0.000 s |
| UNIT-41 | Chặn tạo đơn khi mọi dòng đều có số lượng <= 0 hoặc variantId null | `OrderServiceImplTest#create_invalidQuantitiesOnly_throwsBusinessException` | PASS · 0.006 s |
| UNIT-42 | Tạo đơn thất bại khi biến thể không tồn tại | `OrderServiceImplTest#create_missingVariant_throwsResourceNotFound` | PASS · 0.005 s |
| UNIT-43 | Đặt vượt tồn kho bị chặn BusinessException và không lưu đơn rác | `OrderServiceImplTest#create_insufficientStock_throwsBusinessExceptionAndDoesNotSaveOrder` | PASS · 0.002 s |
| UNIT-44 | Gộp dòng trùng vượt tồn kho vẫn bị phát hiện và chặn chính xác | `OrderServiceImplTest#create_mergedDuplicatesExceedStock_throwsBusinessException` | PASS · 0.005 s |
| UNIT-45 | getDetail hiển thị 'Hệ thống' nếu createdBy bị null (không NPE) | `OrderServiceImplTest#getDetail_nullCreator_displaysSystemNameSafely` | PASS · 0.014 s |
| UNIT-46 | Cập nhật thông tin khách hàng thành công khi đơn đang PENDING | `OrderServiceImplTest#updateCustomerInfo_pendingOrder_updatesSuccessfully` | PASS · 0.004 s |
| UNIT-47 | Chặn sửa thông tin khách hàng khi đơn đã COMPLETED hoặc CANCELLED | `OrderServiceImplTest#updateCustomerInfo_completedOrCancelled_throwsBusinessException` | PASS · 0.004 s |
| UNIT-48 | Chuyển trạng thái PENDING -> CONFIRMED không làm thay đổi tồn kho | `OrderServiceImplTest#updateStatus_pendingToConfirmed_keepsStockUnchanged` | PASS · 0.005 s |
| UNIT-49 | DashboardService tổng hợp đầy đủ 7 chỉ số KPI chính xác | `DashboardAndEntityLogicTest#getStats_aggregatesAllSevenMetrics` | PASS · 0.013 s |
| UNIT-50 | Product.syncMinPrice chọn giá thấp nhất trong biến thể hoạt động và bỏ qua biến thể xóa mềm | `DashboardAndEntityLogicTest#productSyncMinPrice_picksLowestActivePrice` | PASS · 0.008 s |
| UNIT-51 | Product.syncMinPrice xử lý variants null hoặc rỗng đặt minPrice=0 không NPE | `DashboardAndEntityLogicTest#productSyncMinPrice_nullOrEmpty_setsZeroWithoutNpe` | PASS · 0.003 s |
| UNIT-52 | Order.addOrderDetail duy trì liên kết hai chiều giữa Order và OrderDetail | `DashboardAndEntityLogicTest#orderAddOrderDetail_maintainsBidirectionalLink` | PASS · 0.003 s |
| UNIT-53 | Kiểm tra đầy đủ nhãn hiển thị tiếng Việt của OrderStatus và mặc định ProductFilterRequest | `DashboardAndEntityLogicTest#enumsAndFilterDefaults_areConsistent` | PASS · 0.026 s |
| UNIT-54 | RegisterRequest từ chối username ngắn dưới 3 ký tự và mật khẩu dưới 6 ký tự | `DtoBeanValidationTest#registerRequest_shortUsernameAndPassword_failsValidation` | PASS · 0.013 s |
| UNIT-55 | RegisterRequest từ chối định dạng email sai hoặc chuỗi tấn công vào trường email | `DtoBeanValidationTest#registerRequest_invalidEmail_failsValidation` | PASS · 0.003 s |
| UNIT-56 | ProductRequest từ chối SKU trống, tên trống, thiếu brandId/categoryId | `DtoBeanValidationTest#productRequest_missingRequiredFields_failsValidation` | PASS · 0.015 s |
| UNIT-57 | ProductRequest từ chối tồn kho âm, giá âm và SKU vượt 50 ký tự | `DtoBeanValidationTest#productRequest_negativeStockPriceAndLongSku_failsValidation` | PASS · 0.002 s |
| UNIT-58 | ProductVariantRequest từ chối giá bằng 0 hoặc âm (yêu cầu giá > 0) | `DtoBeanValidationTest#variantRequest_zeroOrNegativePrice_failsValidation` | PASS · 0.002 s |
| UNIT-59 | ProductVariantRequest từ chối tồn kho âm, size trống và màu trống | `DtoBeanValidationTest#variantRequest_negativeStockAndBlankFields_failsValidation` | PASS · 0.013 s |
| UNIT-60 | BrandRequest từ chối tên rỗng hoặc vượt quá 100 ký tự | `DtoBeanValidationTest#brandRequest_blankOrTooLong_failsValidation` | PASS · 0.003 s |
| UNIT-61 | CategoryRequest từ chối tên rỗng hoặc mô tả vượt quá 500 ký tự | `DtoBeanValidationTest#categoryRequest_blankNameOrLongDesc_failsValidation` | PASS · 0.000 s |
| UNIT-62 | OrderRequest từ chối thiếu thông tin khách hàng (tên, SĐT, địa chỉ) | `DtoBeanValidationTest#orderRequest_missingCustomerFields_failsValidation` | PASS · 0.063 s |
| UNIT-63 | OrderRequest kiểm tra lồng @Valid OrderItemRequest (từ chối số lượng 0/âm và variantId null) | `DtoBeanValidationTest#orderRequest_invalidNestedItems_failsValidation` | PASS · 0.033 s |

## Tích hợp Spring Boot và H2

| Mã | Thao tác tự động | Kỳ vọng được xác nhận | Bằng chứng JUnit | Kết quả thực tế |
|---|---|---|---|---|
| INT-01 | Đăng nhập bằng khách có đơn và truy vấn lịch sử với dữ liệu hai chủ đơn. | API phiên cho phép USER, lịch sử chỉ trả đơn của chính khách. ADMIN bị từ chối tại API lịch sử cá nhân. | `AccountWorkflowIntegrationTest#customerGetsOnlyOwnOrdersAndCanRestoreStandaloneLogin` | PASS · 0.771 s |
| INT-02 | Đăng nhập ADMIN. Mở danh sách khách, biểu mẫu thêm và biểu mẫu sửa. Gọi API tìm ký tự phần trăm theo nghĩa đen. | Các trang render được. API trả 0 kết quả cho từ khóa thử nghiệm. | `AccountWorkflowIntegrationTest#accountViewsRenderAndFilterInBothEntryPoints` | PASS · 0.664 s |
| INT-03 | Tạo nhân viên, thử cập nhật tài khoản khác nhóm, khóa nhân viên đang có phiên rồi đặt lại mật khẩu. | Tạo thành công, kiểm tra sai nhóm trả 404, khóa chặn phiên và đăng nhập, mật khẩu mới đăng nhập được. | `AccountWorkflowIntegrationTest#adminCanCreateEditLockAndResetStaffWithoutEditingAnotherRole` | PASS · 1.060 s |
| INT-04 | Tạo khách qua API công khai, thử lưu biểu mẫu sửa khi thiếu và khi có CSRF token. | Đăng ký trả 201 với ROLE_USER. Thiếu token trả 403. Yêu cầu hợp lệ chuyển về danh sách. | `AccountWorkflowIntegrationTest#customerRegistrationRemainsOpenAndMvcEditUsesCsrf` | PASS · 0.551 s |
| INT-05 | Mở danh sách khách khi chưa đăng nhập, tải biểu tượng trình duyệt rồi đăng nhập. | Yêu cầu biểu tượng trả 404. Đăng nhập vẫn chuyển về danh sách đã yêu cầu. | `AccountWorkflowIntegrationTest#faviconDoesNotReplaceSavedAccountPage` | PASS · 0.168 s |
| INT-06 | Bật dữ liệu demo. Kiểm tra trang nhân viên đầu, trang khách cuối và yêu cầu một trang vượt phạm vi. | Có 16 nhân viên và 28 khách demo. Trang đầu 12 dòng, trang cuối khách demo 4 dòng. MVC chuyển hướng trang vượt phạm vi. | `AccountWorkflowIntegrationTest#demoAccountsFillMultiplePagesAndMvcShowsNavigation` | PASS · 4.689 s |
| INT-07 | Kiểm tra quyền xóa, CSRF, xóa qua MVC/API, truy vấn lại tài khoản và kiểm tra đơn liên kết. | STAFF bị từ chối. Sai nhóm hoặc xóa lặp trả 404. Xóa loại tài khoản khỏi danh sách, chặn đăng nhập và giữ đơn. | `AccountWorkflowIntegrationTest#adminSoftDeletesAccountAndPreservesOrders` | PASS · 2.327 s |

## Kiểm thử kiểm soát bảo mật

Các ca dưới đây dùng MockMvc với danh tính giả lập trong ứng dụng kiểm thử. Kết quả thể hiện phản hồi mà ca kiểm thử xác nhận.

| Mã | Kiểm soát và phản hồi kỳ vọng | Bằng chứng JUnit | Kết quả thực tế |
|---|---|---|---|
| SEC-01 | [AuthN]: Truy cập GET /api/products không xác thực bị chặn 401 JSON (không hiện popup WWW-Authenticate) | `SecurityAndPentestDefenseMockMvcTest#unauthenticated_getProducts_returns401JsonWithoutPopupHeader` | PASS · 0.012 s |
| SEC-02 | [AuthN]: POST /api/auth/login sai mật khẩu trả về 401 JSON rõ ràng | `SecurityAndPentestDefenseMockMvcTest#login_wrongCredentials_returns401Json` | PASS · 0.489 s |
| SEC-03 | [RBAC/Leo thang đặc quyền]: STAFF gọi POST /api/products bị chặn 403 Forbidden | `SecurityAndPentestDefenseMockMvcTest#staff_postProduct_returns403Forbidden` | PASS · 0.012 s |
| SEC-04 | [RBAC]: STAFF gọi PUT /api/products/1 bị chặn 403 Forbidden | `SecurityAndPentestDefenseMockMvcTest#staff_putProduct_returns403Forbidden` | PASS · 0.022 s |
| SEC-05 | [RBAC]: STAFF gọi DELETE /api/products/1 bị chặn 403 Forbidden | `SecurityAndPentestDefenseMockMvcTest#staff_deleteProduct_returns403Forbidden` | PASS · 0.010 s |
| SEC-06 | [RBAC]: STAFF gọi POST /api/brands bị chặn 403 Forbidden | `SecurityAndPentestDefenseMockMvcTest#staff_postBrand_returns403Forbidden` | PASS · 0.029 s |
| SEC-07 | [RBAC]: STAFF gọi POST /api/categories bị chặn 403 Forbidden | `SecurityAndPentestDefenseMockMvcTest#staff_postCategory_returns403Forbidden` | PASS · 0.029 s |
| SEC-08 | [RBAC]: STAFF gọi DELETE /api/orders/1 bị chặn 403 Forbidden | `SecurityAndPentestDefenseMockMvcTest#staff_deleteOrder_returns403Forbidden` | PASS · 0.012 s |
| SEC-09 | [Web MVC RBAC]: STAFF truy cập trang quản trị /products/new bị chặn 403 | `SecurityAndPentestDefenseMockMvcTest#webMvc_staffAccessAdminPage_returns403` | PASS · 0.019 s |
| SEC-10 | [CSRF Defense]: Gửi POST /brands/save trên Web MVC thiếu CSRF token bị chặn 403 | `SecurityAndPentestDefenseMockMvcTest#webMvc_postWithoutCsrfToken_returns403` | PASS · 0.007 s |
| SEC-11 | Yêu cầu tạo nhân viên ở trạng thái chưa đăng nhập và bằng STAFF. Chưa đăng nhập nhận 401. STAFF nhận 403. | `SecurityAndPentestDefenseMockMvcTest#onlyAdminMayProvisionStaff` | PASS · 0.020 s |
| SEC-12 | Dùng STAFF đọc danh sách khách rồi thử trang danh bạ nhân viên và cập nhật khách. Đọc danh sách khách trả 200. Hai quyền quản trị bị từ chối với 403. | `SecurityAndPentestDefenseMockMvcTest#staffOnlyReadsCustomers` | PASS · 0.024 s |
| SEC-13 | Yêu cầu danh sách khách bằng USER. API từ chối với 403. | `SecurityAndPentestDefenseMockMvcTest#customerCannotAccessAccountDirectory` | PASS · 0.014 s |
| SEC-14 | Tạo khách với dữ liệu biểu mẫu có thêm trường vai trò. Vai trò vẫn do endpoint ấn định là USER, trả 201 và không có trường mật khẩu. | `SecurityAndPentestDefenseMockMvcTest#adminCreatesCustomerWithFixedRoleAndReceivesPublicFields` | PASS · 0.046 s |
| SEC-15 | Thử truy cập trang và API quản trị với USER. Máy chủ từ chối cả trang và API với 403. | `SecurityAndPentestDefenseMockMvcTest#userRole_adminPagesAndApi_returns403Forbidden` | PASS · 0.016 s |

## Đối chiếu lần chạy tự động đầy đủ

| Lớp kiểm thử | Đã chạy | Thất bại | Lỗi | Bỏ qua |
|---|---:|---:|---:|---:|
| `AccountWorkflowIntegrationTest` | 7 | 0 | 0 | 0 |
| `SecurityAndPentestDefenseMockMvcTest` | 26 | 0 | 0 | 0 |
| `AuthServiceImplTest` | 12 | 0 | 0 | 0 |
| `BrandServiceImplTest` | 10 | 0 | 0 | 0 |
| `CategoryServiceImplTest` | 10 | 0 | 0 | 0 |
| `DashboardAndEntityLogicTest` | 6 | 0 | 0 | 0 |
| `OrderServiceImplTest` | 16 | 0 | 0 | 0 |
| `ProductServiceImplTest` | 18 | 0 | 0 | 0 |
| `DtoBeanValidationTest` | 10 | 0 | 0 | 0 |
| **Tổng** | **115** | **0** | **0** | **0** |

Để chạy lại, mở mã nguồn commit d576bb6 trong IntelliJ, chọn JDK 17 và chạy Maven `test`. Surefire sinh các tệp `TEST-*.xml` trong `target/surefire-reports`. Để thử giao diện với dữ liệu mẫu, chạy `ShoeStoreApplication` với Program arguments `--shoestore.demo.accounts=true` trên cơ sở dữ liệu thử nghiệm đã có tài khoản quản trị.

Ca MAN-12 xác nhận nhánh hủy xóa trên trình duyệt. Xóa thực sự, từ chối đăng nhập sau khi xóa và giữ đơn hàng liên kết đã được xác nhận trong INT-07.
