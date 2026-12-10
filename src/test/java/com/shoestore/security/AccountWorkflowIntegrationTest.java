package com.shoestore.security;

import com.shoestore.entity.Order;
import com.shoestore.entity.Role;
import com.shoestore.entity.User;
import com.shoestore.enums.RoleName;
import com.shoestore.repository.OrderRepository;
import com.shoestore.repository.RoleRepository;
import com.shoestore.repository.UserRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.shoestore.dto.request.OrderItemRequest;
import com.shoestore.dto.request.OrderRequest;
import com.shoestore.entity.Brand;
import com.shoestore.entity.Category;
import com.shoestore.entity.Product;
import com.shoestore.entity.ProductVariant;
import com.shoestore.enums.OrderStatus;
import com.shoestore.exception.BusinessException;
import com.shoestore.repository.BrandRepository;
import com.shoestore.repository.CategoryRepository;
import com.shoestore.repository.ProductRepository;
import com.shoestore.repository.ProductVariantRepository;
import com.shoestore.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:accounts;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "shoestore.demo.accounts=true"
})
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AccountWorkflowIntegrationTest {
    private static final String PASSWORD = "fixture-password";
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired OrderRepository orders;
    @Autowired PasswordEncoder encoder;
    @Autowired BrandRepository brands;
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;
    @Autowired ProductVariantRepository variants;
    @Autowired OrderService orderService;
    private User employee;
    private User owner;
    private User other;

    @BeforeAll
    void setup() {
        createUser("test-admin", RoleName.ROLE_ADMIN);
        employee = createUser("test-staff", RoleName.ROLE_STAFF);
        owner = createUser("test-owner", RoleName.ROLE_USER);
        other = createUser("test-other", RoleName.ROLE_USER);
        createOrder("ORDER-OWN", owner);
        createOrder("ORDER-OTHER", other);
    }

    @Test
    void customerGetsOnlyOwnOrdersAndCanRestoreStandaloneLogin() throws Exception {
        mvc.perform(get("/api/auth/me").with(httpBasic(owner.getUsername(), PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));
        mvc.perform(get("/api/public/orders/mine").param("customerId", other.getId().toString())
                        .with(httpBasic(owner.getUsername(), PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].orderCode").value("ORDER-OWN"));
        mvc.perform(get("/api/public/orders/mine").with(httpBasic("test-admin", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void accountViewsRenderAndFilterInBothEntryPoints() throws Exception {
        mvc.perform(get("/accounts/customers").with(httpBasic("test-admin", PASSWORD)))
                .andExpect(status().is3xxRedirection());

        MockHttpSession session = login("test-admin");
        mvc.perform(get("/accounts/customers").session(session).param("query", "test-owner"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("test-owner")));
        mvc.perform(get("/accounts/staff/new").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("confirmPassword")));
        mvc.perform(get("/accounts/customers/" + owner.getId() + "/edit").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("test-owner")));
        mvc.perform(get("/api/accounts/customers").param("query", "%")
                        .with(httpBasic("test-admin", PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void adminCanCreateEditLockAndResetStaffWithoutEditingAnotherRole() throws Exception {
        var admin = httpBasic("test-admin", PASSWORD);
        mvc.perform(post("/api/accounts/staff").with(admin).contentType("application/json").content("""
                {"username":"new-employee","fullName":"Nhân viên mới","email":"new@example.test",
                 "password":"first-password","confirmPassword":"first-password"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.enabled").value(true));
        mvc.perform(put("/api/accounts/staff/" + owner.getId()).with(admin)
                        .contentType("application/json").content(update(false, "")))
                .andExpect(status().isNotFound());

        MockHttpSession session = login(employee.getUsername());
        mvc.perform(put("/api/accounts/staff/" + employee.getId()).with(admin)
                        .contentType("application/json").content(update(false, "")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(get("/dashboard").session(session)).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/api/auth/me").with(httpBasic(employee.getUsername(), PASSWORD)))
                .andExpect(status().isUnauthorized());

        mvc.perform(put("/api/accounts/staff/" + employee.getId()).with(admin)
                        .contentType("application/json").content(update(true, "new-password")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").with(httpBasic(employee.getUsername(), "new-password")))
                .andExpect(status().isOk());
    }

    @Test
    void customerRegistrationRemainsOpenAndMvcEditUsesCsrf() throws Exception {
        mvc.perform(post("/api/auth/register-user").contentType("application/json").content("""
                {"username":"new-customer","fullName":"Khách mới","email":"new-customer@example.test",
                 "password":"first-password","confirmPassword":"first-password"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("ROLE_USER"));
        MockHttpSession session = login("test-admin");
        String edit = "/accounts/customers/" + other.getId() + "/edit";
        mvc.perform(post(edit).session(session)).andExpect(status().isForbidden());
        mvc.perform(post(edit).session(session).with(csrf()).param("fullName", "Khách cập nhật")
                        .param("email", other.getEmail()).param("enabled", "true"))
                .andExpect(redirectedUrl("/accounts/customers"));
    }

    @Test
    void faviconDoesNotReplaceSavedAccountPage() throws Exception {
        var initial = mvc.perform(get("/accounts/customers"))
                .andExpect(redirectedUrlPattern("**/login")).andReturn();
        var session = (MockHttpSession) initial.getRequest().getSession(false);
        mvc.perform(get("/favicon.ico").session(session)).andExpect(status().isNotFound());
        mvc.perform(post("/login").session(session).with(csrf())
                        .param("username", "test-admin").param("password", PASSWORD))
                .andExpect(redirectedUrlPattern("**/accounts/customers?continue"));
    }

    @Test
    void demoAccountsFillMultiplePagesAndMvcShowsNavigation() throws Exception {
        var admin = httpBasic("test-admin", PASSWORD);
        mvc.perform(get("/api/accounts/staff").param("query", "demo_staff_").with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(16))
                .andExpect(jsonPath("$.content", hasSize(12)));
        mvc.perform(get("/api/accounts/customers").param("query", "demo_customer_")
                        .param("page", "2").with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(28))
                .andExpect(jsonPath("$.content", hasSize(4)));
        var session = login("test-admin");
        mvc.perform(get("/accounts/staff").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Trang 1 / 2")));
        mvc.perform(get("/accounts/customers").session(session).param("page", "100"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void adminSoftDeletesAccountAndPreservesOrders() throws Exception {
        var customer = createUser("delete-fixture", RoleName.ROLE_USER);
        createOrder("ORDER-RETAINED", customer);
        String api = "/api/accounts/customers/" + customer.getId();
        String web = "/accounts/customers/" + customer.getId() + "/delete";
        var admin = httpBasic("test-admin", PASSWORD);
        var staffReader = createUser("delete-reader", RoleName.ROLE_STAFF);
        var session = login("test-admin");
        mvc.perform(delete(api).with(httpBasic(staffReader.getUsername(), PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/accounts/staff/" + customer.getId()).with(admin))
                .andExpect(status().isNotFound());
        mvc.perform(get(web).session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Xóa tài khoản?")));
        mvc.perform(post(web).session(session)).andExpect(status().isForbidden());
        var staffToDelete = createUser("staff-delete-fixture", RoleName.ROLE_STAFF);
        mvc.perform(post("/accounts/staff/" + staffToDelete.getId() + "/delete").session(session).with(csrf()))
                .andExpect(redirectedUrl("/accounts/staff"));
        mvc.perform(get("/api/auth/me").with(httpBasic(staffToDelete.getUsername(), PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(api).with(admin)).andExpect(status().isNoContent());
        mvc.perform(delete(api).with(admin)).andExpect(status().isNotFound());
        mvc.perform(get("/api/accounts/customers").param("query", customer.getUsername()).with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/auth/me").with(httpBasic(customer.getUsername(), PASSWORD)))
                .andExpect(status().isUnauthorized());
        org.assertj.core.api.Assertions.assertThat(orders.findAll())
                .anyMatch(order -> order.getOrderCode().equals("ORDER-RETAINED"));
    }

    @Test
    void adminCanRenderAllManagementSections() throws Exception {
        var session = login("test-admin");
        for (String path : List.of("/dashboard", "/products", "/products/new", "/brands", "/brands/new",
                "/categories", "/categories/new", "/orders", "/orders/new", "/accounts/staff", "/accounts/customers")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk());
        }
    }

    @Test
    void adminVariantEditKeepsCorrectUrlAndRejectsWrongProduct() throws Exception {
        var first = createVariant("ADMIN-VARIANT-A");
        var second = createVariant("ADMIN-VARIANT-B");
        var session = login("test-admin");
        String correct = "/products/" + first.getProduct().getId() + "/variants/" + first.getId();
        String wrong = "/products/" + second.getProduct().getId() + "/variants/" + first.getId();
        mvc.perform(get(correct + "/edit").session(session)).andExpect(status().isOk());
        mvc.perform(post(correct + "/update").session(session).with(csrf()))
                .andExpect(status().isOk()).andExpect(content().string(containsString(correct + "/update")));
        mvc.perform(get(wrong + "/edit").session(session)).andExpect(status().isNotFound());
        mvc.perform(post(wrong + "/delete").session(session).with(csrf())).andExpect(status().isNotFound());
        assertThat(variants.findById(first.getId()).orElseThrow().getIsDeleted()).isFalse();
    }

    @Test
    void orderStatusRejectsInvalidInputWith400() throws Exception {
        var admin = httpBasic("test-admin", PASSWORD);
        for (String body : List.of("{}", "{\"status\":\"UNKNOWN\"}")) {
            mvc.perform(patch("/api/orders/1/status").with(admin).contentType("application/json").content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
        }
    }

    @Test
    void concurrentOrdersDoNotOversellAndRepeatedCancellationRestocksOnce() throws Exception {
        var variant = createVariant("ADMIN-STOCK");
        var buyer = createUser("stock-qa-buyer", RoleName.ROLE_USER);
        var request = new OrderRequest();
        request.setCustomerName("Khách QA");
        request.setCustomerPhone("0000000000");
        request.setShippingAddress("Địa chỉ QA");
        var line = new OrderItemRequest();
        line.setProductVariantId(variant.getId());
        line.setQuantity(1);
        request.setItems(List.of(line));

        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            Callable<Long> attempt = () -> {
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA start timed out");
                try {
                    return orderService.create(request, buyer.getUsername());
                } catch (BusinessException insufficientStock) {
                    return -1L;
                }
            };
            var first = executor.submit(attempt);
            var second = executor.submit(attempt);
            start.countDown();
            long firstId = first.get(15, TimeUnit.SECONDS);
            long secondId = second.get(15, TimeUnit.SECONDS);
            assertThat(List.of(firstId, secondId)).contains(-1L);
            long orderId = Math.max(firstId, secondId);
            assertThat(orderId).isPositive();
            assertThat(variants.findById(variant.getId()).orElseThrow().getStockQuantity()).isZero();
            var cancelA = executor.submit(() -> orderService.updateStatus(orderId, OrderStatus.CANCELLED));
            var cancelB = executor.submit(() -> orderService.updateStatus(orderId, OrderStatus.CANCELLED));
            cancelA.get(15, TimeUnit.SECONDS);
            cancelB.get(15, TimeUnit.SECONDS);
            assertThat(variants.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void adminGetsValidationForNameReservedBySoftDeletedBrand() throws Exception {
        Brand removed = Brand.builder().name("Archived QA Brand").build();
        removed.setIsDeleted(true);
        brands.save(removed);
        mvc.perform(post("/api/brands").with(httpBasic("test-admin", PASSWORD))
                        .contentType("application/json").content("{\"name\":\"Archived QA Brand\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
    }

    private ProductVariant createVariant(String sku) {
        Brand brand = brands.save(Brand.builder().name(sku).build());
        Category category = categories.save(Category.builder().name(sku).build());
        Product product = products.save(Product.builder().name(sku).sku(sku).brand(brand).category(category).build());
        return variants.save(ProductVariant.builder().product(product).variantSku(sku + "-42")
                .size("42").color("Đen").price(BigDecimal.valueOf(100000)).stockQuantity(1).build());
    }

    private MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", username).param("password", PASSWORD))
                .andExpect(status().is3xxRedirection()).andReturn().getRequest().getSession(false);
    }

    private User createUser(String username, RoleName name) {
        Role role = roles.findByName(name).orElseGet(() -> roles.save(Role.builder()
                .name(name).description(name.name()).build()));
        return users.save(User.builder().username(username).fullName(username)
                .email(username + "@example.test").password(encoder.encode(PASSWORD)).roles(Set.of(role)).build());
    }

    private void createOrder(String code, User customer) {
        orders.save(Order.builder().orderCode(code).createdBy(customer)
                .customerName("Khách hàng").customerPhone("0900111222").shippingAddress("Địa chỉ mẫu").build());
    }

    private String update(boolean enabled, String password) {
        return """
                {"fullName":"Nhân viên cập nhật","email":"employee-updated@example.test",
                 "enabled":%s,"password":"%s","confirmPassword":"%s"}
                """.formatted(enabled, password, password);
    }
}
