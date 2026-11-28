package com.shoestore.controller.api;

import com.shoestore.dto.request.BrandRequest;
import com.shoestore.entity.Brand;
import com.shoestore.service.BrandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/brands")
@RequiredArgsConstructor
public class BrandApiController {

    private final BrandService brandService;

    @GetMapping
    public List<Map<String, Object>> listBrands() {
        return brandService.findAllActive().stream()
                .map(this::toMap)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody BrandRequest request) {
        Brand created = brandService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody BrandRequest request) {
        Brand updated = brandService.update(id, request);
        return toMap(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        brandService.softDelete(id);
        return Map.of("message", "Đã xóa mềm hãng giày thành công!");
    }

    private Map<String, Object> toMap(Brand b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("name", b.getName());
        m.put("description", b.getDescription());
        m.put("logoUrl", b.getLogoUrl());
        m.put("productCount", brandService.countProductsByBrand(b.getId()));
        m.put("createdAt", b.getCreatedAt());
        return m;
    }
}
