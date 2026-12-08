-- ============================================================================
-- FULL DATABASE + DỮ LIỆU MẪU CHO MICROSOFT SQL SERVER (SSMS)
-- Bấm F5 hoặc Execute để chạy toàn bộ 1 lần duy nhất
-- Tài khoản test: admin / 123456 (ADMIN) và staff / 123456 (STAFF)
-- ============================================================================

IF DB_ID(N'shoe_store_db') IS NULL
BEGIN
    CREATE DATABASE shoe_store_db;
END
GO

USE shoe_store_db;
GO

-- 1. Bảng ROLES
IF OBJECT_ID(N'dbo.roles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.roles (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        name NVARCHAR(30) NOT NULL UNIQUE,
        description NVARCHAR(255)
    );
END
GO

-- 2. Bảng USERS
IF OBJECT_ID(N'dbo.users', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.users (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        username NVARCHAR(50) NOT NULL UNIQUE,
        password NVARCHAR(255) NOT NULL,
        full_name NVARCHAR(100) NOT NULL,
        email NVARCHAR(100) NOT NULL UNIQUE,
        phone NVARCHAR(20),
        enabled BIT NOT NULL DEFAULT 1,
        is_deleted BIT NOT NULL DEFAULT 0,
        created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2(6) DEFAULT SYSDATETIME()
    );
END
GO

-- 3. Bảng USER_ROLES
IF OBJECT_ID(N'dbo.user_roles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.user_roles (
        user_id BIGINT NOT NULL,
        role_id BIGINT NOT NULL,
        PRIMARY KEY (user_id, role_id),
        CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES dbo.users(id),
        CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES dbo.roles(id)
    );
END
GO

-- 4. Bảng BRANDS
IF OBJECT_ID(N'dbo.brands', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.brands (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        name NVARCHAR(100) NOT NULL UNIQUE,
        description NVARCHAR(500),
        logo_url NVARCHAR(500),
        is_deleted BIT NOT NULL DEFAULT 0,
        created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2(6) DEFAULT SYSDATETIME()
    );
END
GO

-- 5. Bảng CATEGORIES
IF OBJECT_ID(N'dbo.categories', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.categories (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        name NVARCHAR(100) NOT NULL UNIQUE,
        description NVARCHAR(500),
        is_deleted BIT NOT NULL DEFAULT 0,
        created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2(6) DEFAULT SYSDATETIME()
    );
END
GO

-- 6. Bảng PRODUCTS
IF OBJECT_ID(N'dbo.products', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.products (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        sku NVARCHAR(50) NOT NULL UNIQUE,
        name NVARCHAR(200) NOT NULL,
        description NVARCHAR(MAX),
        image_url NVARCHAR(500),
        min_price DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
        brand_id BIGINT NOT NULL,
        category_id BIGINT NOT NULL,
        is_deleted BIT NOT NULL DEFAULT 0,
        created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2(6) DEFAULT SYSDATETIME(),
        CONSTRAINT fk_products_brand FOREIGN KEY (brand_id) REFERENCES dbo.brands(id),
        CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES dbo.categories(id)
    );
END
GO

-- 7. Bảng PRODUCT_VARIANTS (Size, Màu sắc, Tồn kho, Giá)
IF OBJECT_ID(N'dbo.product_variants', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.product_variants (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        product_id BIGINT NOT NULL,
        variant_sku NVARCHAR(80) UNIQUE,
        size NVARCHAR(20) NOT NULL,
        color NVARCHAR(50) NOT NULL,
        stock_quantity INT NOT NULL DEFAULT 0,
        price DECIMAL(15, 2) NOT NULL,
        is_deleted BIT NOT NULL DEFAULT 0,
        created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2(6) DEFAULT SYSDATETIME(),
        CONSTRAINT fk_variants_product FOREIGN KEY (product_id) REFERENCES dbo.products(id)
    );
END
GO

-- 8. Bảng ORDERS
IF OBJECT_ID(N'dbo.orders', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.orders (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        order_code NVARCHAR(40) NOT NULL UNIQUE,
        customer_name NVARCHAR(120) NOT NULL,
        customer_phone NVARCHAR(20) NOT NULL,
        shipping_address NVARCHAR(300) NOT NULL,
        note NVARCHAR(500),
        status NVARCHAR(20) NOT NULL DEFAULT N'PENDING',
        total_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
        created_by BIGINT,
        is_deleted BIT NOT NULL DEFAULT 0,
        created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2(6) DEFAULT SYSDATETIME(),
        CONSTRAINT fk_orders_created_by FOREIGN KEY (created_by) REFERENCES dbo.users(id)
    );
END
GO

-- 9. Bảng ORDER_DETAILS
IF OBJECT_ID(N'dbo.order_details', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.order_details (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        order_id BIGINT NOT NULL,
        product_variant_id BIGINT NOT NULL,
        quantity INT NOT NULL,
        unit_price DECIMAL(15, 2) NOT NULL,
        subtotal DECIMAL(15, 2) NOT NULL,
        CONSTRAINT fk_order_details_order FOREIGN KEY (order_id) REFERENCES dbo.orders(id),
        CONSTRAINT fk_order_details_variant FOREIGN KEY (product_variant_id) REFERENCES dbo.product_variants(id)
    );
END
GO

-- ============================================================================
-- NẠP DỮ LIỆU MẪU (Chỉ nạp nếu bảng chưa có dữ liệu)
-- ============================================================================

-- ROLES
IF NOT EXISTS (SELECT 1 FROM dbo.roles)
BEGIN
    SET IDENTITY_INSERT dbo.roles ON;
    INSERT INTO dbo.roles (id, name, description) VALUES
    (1, N'ROLE_ADMIN', N'Quản trị viên - Toàn quyền quản lý hệ thống'),
    (2, N'ROLE_STAFF', N'Nhân viên - Xem sản phẩm, tạo và xử lý đơn hàng'),
    (3, N'ROLE_USER', N'Khách hàng - Mua sắm và đặt hàng trên trang Shop');
    SET IDENTITY_INSERT dbo.roles OFF;
END
GO

-- USERS & USER_ROLES (Mật khẩu 123456 tự động mã hóa BCrypt khi chạy Spring Boot)
IF NOT EXISTS (SELECT 1 FROM dbo.users)
BEGIN
    SET IDENTITY_INSERT dbo.users ON;
    INSERT INTO dbo.users (id, username, password, full_name, email, phone, enabled, is_deleted, created_at, updated_at) VALUES
    (1, N'admin', N'{INIT_123456}', N'Quản Trị Viên', N'admin@shoestore.vn', N'0901000001', 1, 0, SYSDATETIME(), SYSDATETIME()),
    (2, N'staff', N'{INIT_123456}', N'Nhân Viên Bán Hàng', N'staff@shoestore.vn', N'0901000002', 1, 0, SYSDATETIME(), SYSDATETIME()),
    (3, N'user', N'{INIT_123456}', N'Khách Hàng ShoeStore', N'user@shoestore.vn', N'0901000003', 1, 0, SYSDATETIME(), SYSDATETIME());
    SET IDENTITY_INSERT dbo.users OFF;

    INSERT INTO dbo.user_roles (user_id, role_id) VALUES
    (1, 1),
    (2, 2),
    (3, 3);
END
GO

-- BRANDS
IF NOT EXISTS (SELECT 1 FROM dbo.brands)
BEGIN
    SET IDENTITY_INSERT dbo.brands ON;
    INSERT INTO dbo.brands (id, name, description, logo_url, is_deleted, created_at, updated_at) VALUES
    (1, N'Nike', N'Thương hiệu thể thao hàng đầu thế giới từ Mỹ - Just Do It.', NULL, 0, SYSDATETIME(), SYSDATETIME()),
    (2, N'Adidas', N'Thương hiệu thể thao biểu tượng 3 sọc nổi tiếng từ Đức.', NULL, 0, SYSDATETIME(), SYSDATETIME()),
    (3, N'Puma', N'Thương hiệu giày thể thao và thời trang năng động từ Đức.', NULL, 0, SYSDATETIME(), SYSDATETIME()),
    (4, N'New Balance', N'Nổi tiếng với dòng giày chạy bộ và lifestyle cực kỳ êm ái.', NULL, 0, SYSDATETIME(), SYSDATETIME()),
    (5, N'Converse', N'Biểu tượng sneaker cổ điển vượt thời gian.', NULL, 0, SYSDATETIME(), SYSDATETIME());
    SET IDENTITY_INSERT dbo.brands OFF;
END
GO

-- CATEGORIES
IF NOT EXISTS (SELECT 1 FROM dbo.categories)
BEGIN
    SET IDENTITY_INSERT dbo.categories ON;
    INSERT INTO dbo.categories (id, name, description, is_deleted, created_at, updated_at) VALUES
    (1, N'Giày Sneaker / Thời trang', N'Giày đi hằng ngày, phối đồ streetwear và casual.', 0, SYSDATETIME(), SYSDATETIME()),
    (2, N'Giày Chạy Bộ (Running)', N'Trọng lượng nhẹ, đệm êm hỗ trợ chạy bộ đường dài.', 0, SYSDATETIME(), SYSDATETIME()),
    (3, N'Giày Bóng Rổ', N'Hỗ trợ cổ chân, độ bám sân cao và bật nhảy tốt.', 0, SYSDATETIME(), SYSDATETIME()),
    (4, N'Giày Tập Gym / Training', N'Đế phẳng ổn định cho các bài tập tạ và thể hình.', 0, SYSDATETIME(), SYSDATETIME());
    SET IDENTITY_INSERT dbo.categories OFF;
END
GO

-- PRODUCTS
IF NOT EXISTS (SELECT 1 FROM dbo.products)
BEGIN
    SET IDENTITY_INSERT dbo.products ON;
    INSERT INTO dbo.products (id, sku, name, description, image_url, min_price, brand_id, category_id, is_deleted, created_at, updated_at) VALUES
    (1, N'NK-AF1-001', N'Nike Air Force 1 ''07', N'Thiết kế da cổ điển, đệm Nike Air êm ái suốt ngày dài, dễ phối mọi phong cách.', N'https://images.unsplash.com/photo-1600269452121-4f2416e55c28?w=600', 2650000.00, 1, 1, 0, SYSDATETIME(), SYSDATETIME()),
    (2, N'NK-PEG41-002', N'Nike Air Zoom Pegasus 41', N'Giày chạy bộ trang bị bộ đệm ReactX kết hợp hai túi khí Air Zoom đàn hồi vượt trội.', N'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600', 3450000.00, 1, 2, 0, SYSDATETIME(), SYSDATETIME()),
    (3, N'AD-UB23-003', N'Adidas Ultraboost Light', N'Đế Boost thế hệ mới nhẹ hơn 30%, thân giày Primeknit ôm chân thoáng khí.', N'https://images.unsplash.com/photo-1608231387042-66d1773070a5?w=600', 4100000.00, 2, 2, 0, SYSDATETIME(), SYSDATETIME()),
    (4, N'AD-SAMBA-004', N'Adidas Samba OG', N'Huyền thoại sân cỏ trong nhà nay trở thành biểu tượng thời trang đường phố.', N'https://images.unsplash.com/photo-1587563871167-1ee9c731aefb?w=600', 2500000.00, 2, 1, 0, SYSDATETIME(), SYSDATETIME()),
    (5, N'PM-RSX-005', N'Puma RS-X Efekt', N'Phong cách chunky retro cá tính với phối màu nổi bật và đệm Running System.', N'https://images.unsplash.com/photo-1605348532760-6753d2c43329?w=600', 2390000.00, 3, 1, 0, SYSDATETIME(), SYSDATETIME()),
    (6, N'NB-530-006', N'New Balance 530 Retro', N'Giày lifestyle lưới thoáng khí kết hợp công nghệ đệm ABZORB cực êm.', N'https://images.unsplash.com/photo-1539185441755-769473a23570?w=600', 2790000.00, 4, 1, 0, SYSDATETIME(), SYSDATETIME()),
    (7, N'CV-CH70-007', N'Converse Chuck 70 High', N'Vải canvas dày dặn, đế cao su ngà cổ điển cùng đệm OrthoLite cải tiến.', N'https://images.unsplash.com/photo-1607522370275-f14206abe5d3?w=600', 1850000.00, 5, 1, 0, SYSDATETIME(), SYSDATETIME()),
    (8, N'NK-LB21-008', N'Nike LeBron 21', N'Giày bóng rổ cao cấp hỗ trợ bứt tốc, khóa gót chắc chắn và giảm chấn tối ưu.', N'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?w=600', 4850000.00, 1, 3, 0, SYSDATETIME(), SYSDATETIME());
    SET IDENTITY_INSERT dbo.products OFF;
END
GO

-- PRODUCT_VARIANTS
IF NOT EXISTS (SELECT 1 FROM dbo.product_variants)
BEGIN
    SET IDENTITY_INSERT dbo.product_variants ON;
    INSERT INTO dbo.product_variants (id, product_id, variant_sku, size, color, stock_quantity, price, is_deleted, created_at, updated_at) VALUES
    (1, 1, N'NK-AF1-39-WHT', N'39', N'Trắng', 18, 2650000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (2, 1, N'NK-AF1-40-WHT', N'40', N'Trắng', 25, 2650000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (3, 1, N'NK-AF1-41-WHT', N'41', N'Trắng', 20, 2650000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (4, 1, N'NK-AF1-42-BLK', N'42', N'Đen', 14, 2750000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (5, 2, N'NK-PEG41-40-RED', N'40', N'Đỏ', 12, 3450000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (6, 2, N'NK-PEG41-41-RED', N'41', N'Đỏ', 15, 3450000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (7, 2, N'NK-PEG41-42-BLK', N'42', N'Đen', 10, 3550000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (8, 3, N'AD-UB23-40-WHT', N'40', N'Trắng', 11, 4100000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (9, 3, N'AD-UB23-41-BLK', N'41', N'Đen', 16, 4100000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (10, 3, N'AD-UB23-43-NVY', N'43', N'Xanh Navy', 9, 4250000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (11, 4, N'AD-SAMBA-38-WHT', N'38', N'Trắng', 22, 2500000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (12, 4, N'AD-SAMBA-39-WHT', N'39', N'Trắng', 19, 2500000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (13, 4, N'AD-SAMBA-41-BLK', N'41', N'Đen', 14, 2590000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (14, 5, N'PM-RSX-40-GRY', N'40', N'Xám', 15, 2390000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (15, 5, N'PM-RSX-42-BLK', N'42', N'Đen', 12, 2490000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (16, 6, N'NB-530-38-SLV', N'38', N'Trắng', 20, 2790000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (17, 6, N'NB-530-39-GRY', N'39', N'Xám', 17, 2790000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (18, 6, N'NB-530-41-NVY', N'41', N'Xanh Navy', 13, 2890000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (19, 7, N'CV-CH70-38-BLK', N'38', N'Đen', 24, 1850000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (20, 7, N'CV-CH70-40-WHT', N'40', N'Trắng', 21, 1850000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (21, 7, N'CV-CH70-42-BLK', N'42', N'Đen', 16, 1950000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (22, 8, N'NK-LB21-42-RED', N'42', N'Đỏ', 8, 4850000.00, 0, SYSDATETIME(), SYSDATETIME()),
    (23, 8, N'NK-LB21-43-BLK', N'43', N'Đen', 7, 4950000.00, 0, SYSDATETIME(), SYSDATETIME());
    SET IDENTITY_INSERT dbo.product_variants OFF;
END
GO

-- ORDERS & ORDER_DETAILS
IF NOT EXISTS (SELECT 1 FROM dbo.orders)
BEGIN
    SET IDENTITY_INSERT dbo.orders ON;
    INSERT INTO dbo.orders (id, order_code, customer_name, customer_phone, shipping_address, note, status, total_amount, created_by, is_deleted, created_at, updated_at) VALUES
    (1, N'ORD-20261127-DEMO1', N'Nguyễn Hoàng Nam', N'0912345678', N'123 Lê Lợi, Quận 1, TP. Hồ Chí Minh', N'Giao giờ hành chính', N'COMPLETED', 5300000.00, 1, 0, SYSDATETIME(), SYSDATETIME()),
    (2, N'ORD-20261127-DEMO2', N'Trần Thị Thu Hà', N'0987654321', N'45 Cầu Giấy, Hà Nội', N'Gọi trước khi giao 15 phút', N'PENDING', 4350000.00, 2, 0, SYSDATETIME(), SYSDATETIME());
    SET IDENTITY_INSERT dbo.orders OFF;

    SET IDENTITY_INSERT dbo.order_details ON;
    INSERT INTO dbo.order_details (id, order_id, product_variant_id, quantity, unit_price, subtotal) VALUES
    (1, 1, 2, 2, 2650000.00, 5300000.00),
    (2, 2, 11, 1, 2500000.00, 2500000.00),
    (3, 2, 19, 1, 1850000.00, 1850000.00);
    SET IDENTITY_INSERT dbo.order_details OFF;
END
GO

PRINT N'Khởi tạo database shoe_store_db thành công!';
GO
