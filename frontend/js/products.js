/**
 * Quản lý Sản phẩm, Lọc đa điều kiện & Biến thể — Phụ trách: Võ Văn Nam (PH72639)
 */
const ProductsModule = (() => {
    let currentPage = 0;
    let filterMeta = { brands: [], categories: [], sizes: [], colors: [] };
    let currentDetailProduct = null;

    async function loadFilterMeta() {
        try {
            filterMeta = await ApiClient.request("/products/filters");
            fillSelect("filterBrand", filterMeta.brands, "-- Tất cả hãng --", b => b.id, b => b.name);
            fillSelect("filterCategory", filterMeta.categories, "-- Tất cả danh mục --", c => c.id, c => c.name);
            fillSelect("filterSize", filterMeta.sizes, "Size", s => s, s => `Size ${s}`);
            fillSelect("filterColor", filterMeta.colors, "-- Màu sắc --", c => c, c => c);

            fillSelect("prodBrandId", filterMeta.brands, "-- Chọn hãng giày --", b => b.id, b => b.name);
            fillSelect("prodCategoryId", filterMeta.categories, "-- Chọn danh mục --", c => c.id, c => c.name);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function fillSelect(elId, list, placeholder, valFn, labelFn) {
        const el = document.getElementById(elId);
        if (!el) return;
        const prev = el.value;
        el.innerHTML = `<option value="">${placeholder}</option>` +
            (list || []).map(x => `<option value="${App.escapeHtml(String(valFn(x)))}">${App.escapeHtml(String(labelFn(x)))}</option>`).join("");
        if (prev) el.value = prev;
    }

    function buildQuery(page) {
        const params = new URLSearchParams();
        params.set("page", page);
        params.set("pageSize", 8);
        const mapping = {
            keyword: "filterKeyword",
            brandId: "filterBrand",
            categoryId: "filterCategory",
            size: "filterSize",
            color: "filterColor",
            minPrice: "filterMinPrice",
            maxPrice: "filterMaxPrice",
            sortBy: "filterSort"
        };
        Object.entries(mapping).forEach(([key, id]) => {
            const val = document.getElementById(id)?.value?.trim();
            if (val) params.set(key, val);
        });
        return params.toString();
    }

    async function loadProducts(page = 0) {
        currentPage = page;
        const tbody = document.getElementById("productsTableBody");
        tbody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">Đang tải danh sách sản phẩm...</td></tr>`;
        try {
            const data = await ApiClient.request(`/products?${buildQuery(page)}`);
            const items = data.content || [];
            const isAdmin = !!ApiClient.getUser()?.isAdmin;

            tbody.innerHTML = items.length
                ? items.map(p => `
                    <tr>
                        <td><span class="badge bg-light text-dark border">${App.escapeHtml(p.sku)}</span></td>
                        <td>
                            <div class="d-flex align-items-center gap-2">
                                <img src="${App.safeImg(p.imageUrl)}" class="product-thumb" alt="">
                                <div class="fw-semibold">${App.escapeHtml(p.name)}</div>
                            </div>
                        </td>
                        <td class="small">
                            <span class="badge bg-primary bg-opacity-10 text-primary">${App.escapeHtml(p.brandName)}</span><br>
                            <span class="text-muted">${App.escapeHtml(p.categoryName)}</span>
                        </td>
                        <td class="fw-bold text-danger small">
                            ${App.formatVnd(p.minPrice)}
                            ${p.maxPrice && p.maxPrice !== p.minPrice ? `<br><small class="text-muted fw-normal">→ ${App.formatVnd(p.maxPrice)}</small>` : ""}
                        </td>
                        <td class="text-center small">
                            <span class="badge bg-secondary">${p.variantCount} biến thể</span><br>
                            <span class="${p.totalStock > 0 ? "text-success" : "text-danger"} fw-semibold">Tồn: ${p.totalStock}</span>
                        </td>
                        <td class="small">
                            <div>Size: ${(p.sizes || []).join(", ") || "—"}</div>
                            <div class="text-muted">Màu: ${(p.colors || []).join(", ") || "—"}</div>
                        </td>
                        <td class="text-end">
                            <button class="btn btn-sm btn-outline-info me-1" title="Chi tiết & Biến thể" onclick="ProductsModule.openProductDetail(${p.id})"><i class="bi bi-eye"></i></button>
                            ${isAdmin ? `
                            <button class="btn btn-sm btn-outline-primary me-1" title="Sửa" onclick="ProductsModule.openProductModal(${p.id})"><i class="bi bi-pencil"></i></button>
                            <button class="btn btn-sm btn-outline-danger" title="Xóa mềm" onclick="ProductsModule.deleteProduct(${p.id}, '${App.escapeJs(p.name)}')"><i class="bi bi-trash"></i></button>` : ""}
                        </td>
                    </tr>`).join("")
                : `<tr><td colspan="7" class="text-center py-4 text-muted">Không tìm thấy sản phẩm phù hợp bộ lọc</td></tr>`;

            document.getElementById("productsPageInfo").textContent =
                `Trang ${(data.number || 0) + 1}/${Math.max(1, data.totalPages || 1)} · Tổng ${data.totalElements || 0} sản phẩm`;
            App.renderPagination("productsPagination", data.number || 0, data.totalPages || 0, "ProductsModule.loadProducts");
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function applyFilter(event) {
        event.preventDefault();
        loadProducts(0);
    }

    function resetFilter() {
        document.getElementById("productFilterForm").reset();
        loadProducts(0);
    }

    async function openProductModal(id = null) {
        await loadFilterMeta();
        const isEdit = !!id;
        document.getElementById("productModalTitle").textContent = isEdit ? "Cập nhật thông tin sản phẩm" : "Thêm sản phẩm mới";
        document.getElementById("initialVariantBox").classList.toggle("d-none", isEdit);
        document.getElementById("prodId").value = id || "";

        if (isEdit) {
            try {
                const detail = await ApiClient.request(`/products/${id}`);
                document.getElementById("prodSku").value = detail.sku || "";
                document.getElementById("prodName").value = detail.name || "";
                document.getElementById("prodBrandId").value = detail.brandId || "";
                document.getElementById("prodCategoryId").value = detail.categoryId || "";
                document.getElementById("prodImageUrl").value = detail.imageUrl || "";
                document.getElementById("prodDescription").value = detail.description || "";
            } catch (err) {
                return ApiClient.showToast(err.message, "danger");
            }
        } else {
            ["prodSku", "prodName", "prodBrandId", "prodCategoryId", "prodImageUrl", "prodDescription",
             "initSize", "initColor", "initStock", "initPrice"].forEach(fid => {
                document.getElementById(fid).value = "";
            });
        }
        bootstrap.Modal.getOrCreateInstance(document.getElementById("productModal")).show();
    }

    async function saveProduct(event) {
        event.preventDefault();
        const id = document.getElementById("prodId").value;
        const payload = {
            sku: document.getElementById("prodSku").value.trim(),
            name: document.getElementById("prodName").value.trim(),
            brandId: Number(document.getElementById("prodBrandId").value),
            categoryId: Number(document.getElementById("prodCategoryId").value),
            imageUrl: document.getElementById("prodImageUrl").value.trim(),
            description: document.getElementById("prodDescription").value.trim()
        };
        if (!id) {
            const initSize = document.getElementById("initSize").value.trim();
            const initColor = document.getElementById("initColor").value.trim();
            const initStock = document.getElementById("initStock").value;
            const initPrice = document.getElementById("initPrice").value;
            if (initSize) payload.initialSize = initSize;
            if (initColor) payload.initialColor = initColor;
            if (initStock !== "") payload.initialStock = Number(initStock);
            if (initPrice !== "") payload.initialPrice = Number(initPrice);
        }

        try {
            const res = await ApiClient.request(id ? `/products/${id}` : "/products", {
                method: id ? "PUT" : "POST",
                body: JSON.stringify(payload)
            });
            bootstrap.Modal.getInstance(document.getElementById("productModal")).hide();
            ApiClient.showToast(res.message || "Lưu sản phẩm thành công!");
            await loadFilterMeta();
            loadProducts(currentPage);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function deleteProduct(id, name) {
        if (!confirm(`Xác nhận xóa mềm sản phẩm "${name}"?`)) return;
        try {
            const res = await ApiClient.request(`/products/${id}`, { method: "DELETE" });
            ApiClient.showToast(res.message || "Đã xóa mềm sản phẩm!");
            loadProducts(currentPage);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function openProductDetail(id) {
        try {
            currentDetailProduct = await ApiClient.request(`/products/${id}`);
            const p = currentDetailProduct;
            document.getElementById("detailProductTitle").textContent = p.name;
            document.getElementById("detailProductImg").src = App.safeImg(p.imageUrl);
            document.getElementById("detailProductSku").textContent = p.sku;
            document.getElementById("detailProductBrand").textContent = p.brandName;
            document.getElementById("detailProductCat").textContent = p.categoryName;
            document.getElementById("detailProductDesc").textContent = p.description || "Chưa có mô tả chi tiết.";
            document.getElementById("detailProductMinPrice").textContent = App.formatVnd(p.minPrice);
            document.getElementById("detailProductStock").textContent = `${p.totalStock} đôi`;
            document.getElementById("varProductId").value = p.id;
            toggleVariantForm(false);

            const isAdmin = !!ApiClient.getUser()?.isAdmin;
            const vBody = document.getElementById("detailVariantsBody");
            const vars = p.variants || [];
            vBody.innerHTML = vars.length
                ? vars.map(v => `
                    <tr>
                        <td><code>${App.escapeHtml(v.variantSku || "—")}</code></td>
                        <td><span class="badge bg-dark">Size ${App.escapeHtml(v.size)}</span></td>
                        <td>${App.escapeHtml(v.color)}</td>
                        <td class="text-center fw-semibold ${v.stockQuantity > 0 ? "text-success" : "text-danger"}">${v.stockQuantity}</td>
                        <td class="text-end fw-semibold text-danger">${App.formatVnd(v.price)}</td>
                        ${isAdmin ? `<td class="text-end">
                            <button class="btn btn-sm btn-outline-primary me-1" onclick="ProductsModule.editVariant(${v.id})"><i class="bi bi-pencil"></i></button>
                            <button class="btn btn-sm btn-outline-danger" onclick="ProductsModule.deleteVariant(${v.id})"><i class="bi bi-trash"></i></button>
                        </td>` : `<td class="d-none"></td>`}
                    </tr>`).join("")
                : `<tr><td colspan="6" class="text-center py-3 text-muted">Sản phẩm chưa có biến thể nào</td></tr>`;

            bootstrap.Modal.getOrCreateInstance(document.getElementById("productDetailModal")).show();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function toggleVariantForm(show) {
        const form = document.getElementById("variantInlineForm");
        form.classList.toggle("d-none", !show);
        if (show && !document.getElementById("varId").value) {
            ["varSku", "varSize", "varColor", "varStock", "varPrice"].forEach(id => document.getElementById(id).value = "");
        }
        if (!show) document.getElementById("varId").value = "";
    }

    function editVariant(variantId) {
        const v = (currentDetailProduct?.variants || []).find(x => x.id === variantId);
        if (!v) return;
        document.getElementById("varId").value = v.id;
        document.getElementById("varSku").value = v.variantSku || "";
        document.getElementById("varSize").value = v.size || "";
        document.getElementById("varColor").value = v.color || "";
        document.getElementById("varStock").value = v.stockQuantity ?? 0;
        document.getElementById("varPrice").value = v.price ?? 0;
        toggleVariantForm(true);
    }

    async function saveVariant(event) {
        event.preventDefault();
        const varId = document.getElementById("varId").value;
        const productId = document.getElementById("varProductId").value;
        const payload = {
            productId: Number(productId),
            variantSku: document.getElementById("varSku").value.trim(),
            size: document.getElementById("varSize").value.trim(),
            color: document.getElementById("varColor").value.trim(),
            stockQuantity: Number(document.getElementById("varStock").value),
            price: Number(document.getElementById("varPrice").value)
        };
        try {
            const url = varId ? `/products/variants/${varId}` : `/products/${productId}/variants`;
            const res = await ApiClient.request(url, {
                method: varId ? "PUT" : "POST",
                body: JSON.stringify(payload)
            });
            ApiClient.showToast(res.message || "Lưu biến thể thành công!");
            await openProductDetail(Number(productId));
            loadProducts(currentPage);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function deleteVariant(variantId) {
        if (!confirm("Xác nhận xóa mềm biến thể này?")) return;
        try {
            const res = await ApiClient.request(`/products/variants/${variantId}`, { method: "DELETE" });
            ApiClient.showToast(res.message || "Đã xóa mềm biến thể!");
            await openProductDetail(currentDetailProduct.id);
            loadProducts(currentPage);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    return {
        loadFilterMeta, loadProducts, applyFilter, resetFilter,
        openProductModal, saveProduct, deleteProduct,
        openProductDetail, toggleVariantForm, editVariant, saveVariant, deleteVariant
    };
})();
