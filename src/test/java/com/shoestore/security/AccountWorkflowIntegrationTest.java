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
        "spring.jpa.show-sql=false"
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
