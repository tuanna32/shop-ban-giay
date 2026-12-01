package com.shoestore.validation;

import com.shoestore.dto.request.*;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Negative Input & Bean Validation Tests - Dữ liệu sai (TC-073 -> TC-082)")
class DtoBeanValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("TC-073: RegisterRequest từ chối username ngắn dưới 3 ký tự và mật khẩu dưới 6 ký tự")
    void registerRequest_shortUsernameAndPassword_failsValidation() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("ab");
        req.setPassword("12345");
        req.setConfirmPassword("12345");
        req.setFullName("Test");
        req.setEmail("test@shoestore.vn");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("username", "password");
    }

    @Test
    @DisplayName("TC-074: RegisterRequest từ chối định dạng email sai hoặc chuỗi tấn công vào trường email")
    void registerRequest_invalidEmail_failsValidation() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("staff09");
        req.setPassword("123456");
        req.setConfirmPassword("123456");
        req.setFullName("Test");
        req.setEmail("admin' OR 1=1 --");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("email");
    }

    @Test
    @DisplayName("TC-075: ProductRequest từ chối SKU trống, tên trống, thiếu brandId/categoryId")
    void productRequest_missingRequiredFields_failsValidation() {
        ProductRequest req = new ProductRequest();
        req.setSku("   ");
        req.setName("");

        Set<ConstraintViolation<ProductRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("sku", "name", "brandId", "categoryId");
    }

    @Test
    @DisplayName("TC-076: ProductRequest từ chối tồn kho âm, giá âm và SKU vượt 50 ký tự")
    void productRequest_negativeStockPriceAndLongSku_failsValidation() {
        ProductRequest req = new ProductRequest();
        req.setSku("A".repeat(55));
        req.setName("Valid Shoe");
        req.setBrandId(1L);
        req.setCategoryId(1L);
        req.setInitialStock(-10);
        req.setInitialPrice(BigDecimal.valueOf(-50000));

        Set<ConstraintViolation<ProductRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("sku", "initialStock", "initialPrice");
    }

    @Test
    @DisplayName("TC-077: ProductVariantRequest từ chối giá bằng 0 hoặc âm (yêu cầu giá > 0)")
    void variantRequest_zeroOrNegativePrice_failsValidation() {
        ProductVariantRequest req = new ProductVariantRequest();
        req.setSize("41");
        req.setColor("Đen");
        req.setStockQuantity(5);
        req.setPrice(BigDecimal.ZERO);

        Set<ConstraintViolation<ProductVariantRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("price");
    }

    @Test
    @DisplayName("TC-078: ProductVariantRequest từ chối tồn kho âm, size trống và màu trống")
    void variantRequest_negativeStockAndBlankFields_failsValidation() {
        ProductVariantRequest req = new ProductVariantRequest();
        req.setSize("");
        req.setColor("  ");
        req.setStockQuantity(-1);
        req.setPrice(BigDecimal.valueOf(100000));

        Set<ConstraintViolation<ProductVariantRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("size", "color", "stockQuantity");
    }

    @Test
    @DisplayName("TC-079: BrandRequest từ chối tên rỗng hoặc vượt quá 100 ký tự")
    void brandRequest_blankOrTooLong_failsValidation() {
        BrandRequest blank = new BrandRequest();
        blank.setName("   ");
        BrandRequest longName = new BrandRequest();
        longName.setName("B".repeat(101));

        assertThat(validator.validate(blank)).isNotEmpty();
        assertThat(validator.validate(longName)).isNotEmpty();
    }

    @Test
    @DisplayName("TC-080: CategoryRequest từ chối tên rỗng hoặc mô tả vượt quá 500 ký tự")
    void categoryRequest_blankNameOrLongDesc_failsValidation() {
        CategoryRequest req = new CategoryRequest();
        req.setName("");
        req.setDescription("D".repeat(501));

        Set<ConstraintViolation<CategoryRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("name", "description");
    }

    @Test
    @DisplayName("TC-081: OrderRequest từ chối thiếu thông tin khách hàng (tên, SĐT, địa chỉ)")
    void orderRequest_missingCustomerFields_failsValidation() {
        OrderRequest req = new OrderRequest();
        req.setCustomerName("");
        req.setCustomerPhone("  ");
        req.setShippingAddress("");

        Set<ConstraintViolation<OrderRequest>> violations = validator.validate(req);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("customerName", "customerPhone", "shippingAddress");
    }

    @Test
    @DisplayName("TC-082: OrderRequest kiểm tra lồng @Valid OrderItemRequest (từ chối số lượng 0/âm và variantId null)")
    void orderRequest_invalidNestedItems_failsValidation() {
        OrderRequest req = new OrderRequest();
        req.setCustomerName("Nguyễn Văn A");
        req.setCustomerPhone("0909000111");
        req.setShippingAddress("TP.HCM");
        req.setItems(List.of(new OrderItemRequest(null, 0)));

        Set<ConstraintViolation<OrderRequest>> violations = validator.validate(req);

        assertThat(violations).hasSize(2);
    }
}
