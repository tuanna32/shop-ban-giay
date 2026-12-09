package com.shoestore.controller.api;

import com.shoestore.dto.request.AccountUpdateRequest;
import com.shoestore.dto.request.RegisterRequest;
import com.shoestore.dto.response.AccountResponse;
import com.shoestore.enums.RoleName;
import com.shoestore.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountApiController {
    private final AccountService accounts;

    @GetMapping("/staff")
    public Page<AccountResponse> staff(@RequestParam(defaultValue = "") String query,
                                       @RequestParam(required = false) Boolean enabled,
                                       @RequestParam(defaultValue = "0") int page) {
        return accounts.list(RoleName.ROLE_STAFF, query, enabled, page);
    }

    @GetMapping("/customers")
    public Page<AccountResponse> customers(@RequestParam(defaultValue = "") String query,
                                           @RequestParam(required = false) Boolean enabled,
                                           @RequestParam(defaultValue = "0") int page) {
        return accounts.list(RoleName.ROLE_USER, query, enabled, page);
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createStaff(@Valid @RequestBody RegisterRequest request) {
        return accounts.create(RoleName.ROLE_STAFF, request);
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createCustomer(@Valid @RequestBody RegisterRequest request) {
        return accounts.create(RoleName.ROLE_USER, request);
    }

    @DeleteMapping("/staff/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStaff(@PathVariable Long id) {
        accounts.delete(RoleName.ROLE_STAFF, id);
    }

    @DeleteMapping("/customers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomer(@PathVariable Long id) {
        accounts.delete(RoleName.ROLE_USER, id);
    }

    @PutMapping("/staff/{id}")
    public AccountResponse updateStaff(@PathVariable Long id, @Valid @RequestBody AccountUpdateRequest request) {
        return accounts.update(RoleName.ROLE_STAFF, id, request);
    }

    @PutMapping("/customers/{id}")
    public AccountResponse updateCustomer(@PathVariable Long id, @Valid @RequestBody AccountUpdateRequest request) {
        return accounts.update(RoleName.ROLE_USER, id, request);
    }
}
