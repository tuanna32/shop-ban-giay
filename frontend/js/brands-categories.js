/**
 * CRUD Hãng giày (Brands) & Danh mục (Categories) — Phụ trách: Nguyễn Minh Đức (TH06556)
 */
const BrandsCategoriesModule = (() => {
    let brandCache = [];
    let categoryCache = [];

    async function loadBrands() {
        const tbody = document.getElementById("brandsTableBody");
        tbody.innerHTML = `<tr><td colspan="5" class="text-center py-4 text-muted">Đang tải danh sách hãng...</td></tr>`;
        try {
            brandCache = await ApiClient.request("/brands");
            const isAdmin = !!ApiClient.getUser()?.isAdmin;
            tbody.innerHTML = brandCache.length
                ? brandCache.map(b => `
                    <tr>
                        <td class="text-muted">#${b.id}</td>
                        <td class="fw-semibold">${App.escapeHtml(b.name)}</td>
                        <td class="text-muted small">${App.escapeHtml(b.description || "—")}</td>
                        <td class="text-center"><span class="badge bg-info text-dark">${b.productCount} sản phẩm</span></td>
                        ${isAdmin ? `<td class="text-end">
                            <button class="btn btn-sm btn-outline-primary me-1" onclick="BrandsCategoriesModule.openBrandModal(${b.id})"><i class="bi bi-pencil"></i></button>
                            <button class="btn btn-sm btn-outline-danger" onclick="BrandsCategoriesModule.deleteBrand(${b.id}, '${App.escapeJs(b.name)}')"><i class="bi bi-trash"></i></button>
                        </td>` : `<td class="d-none"></td>`}
                    </tr>`).join("")
                : `<tr><td colspan="5" class="text-center py-4 text-muted">Chưa có hãng giày nào</td></tr>`;
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function openBrandModal(id = null) {
        const item = id ? brandCache.find(b => b.id === id) : null;
        document.getElementById("brandModalTitle").textContent = item ? "Cập nhật hãng giày" : "Thêm hãng giày mới";
        document.getElementById("brandId").value = item ? item.id : "";
        document.getElementById("brandName").value = item ? item.name : "";
        document.getElementById("brandDesc").value = item ? (item.description || "") : "";
        document.getElementById("brandLogo").value = item ? (item.logoUrl || "") : "";
        bootstrap.Modal.getOrCreateInstance(document.getElementById("brandModal")).show();
    }

    async function saveBrand(event) {
        event.preventDefault();
        const id = document.getElementById("brandId").value;
        const payload = {
            name: document.getElementById("brandName").value.trim(),
            description: document.getElementById("brandDesc").value.trim(),
            logoUrl: document.getElementById("brandLogo").value.trim()
        };
        try {
            await ApiClient.request(id ? `/brands/${id}` : "/brands", {
                method: id ? "PUT" : "POST",
                body: JSON.stringify(payload)
            });
            bootstrap.Modal.getInstance(document.getElementById("brandModal")).hide();
            ApiClient.showToast(id ? "Cập nhật hãng thành công!" : "Thêm hãng giày mới thành công!");
            loadBrands();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function deleteBrand(id, name) {
        if (!confirm(`Xác nhận xóa mềm hãng "${name}"?`)) return;
        try {
            const res = await ApiClient.request(`/brands/${id}`, { method: "DELETE" });
            ApiClient.showToast(res.message || "Đã xóa mềm hãng!");
            loadBrands();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function loadCategories() {
        const tbody = document.getElementById("categoriesTableBody");
        tbody.innerHTML = `<tr><td colspan="5" class="text-center py-4 text-muted">Đang tải danh mục...</td></tr>`;
        try {
            categoryCache = await ApiClient.request("/categories");
            const isAdmin = !!ApiClient.getUser()?.isAdmin;
            tbody.innerHTML = categoryCache.length
                ? categoryCache.map(c => `
                    <tr>
                        <td class="text-muted">#${c.id}</td>
                        <td class="fw-semibold">${App.escapeHtml(c.name)}</td>
                        <td class="text-muted small">${App.escapeHtml(c.description || "—")}</td>
                        <td class="text-center"><span class="badge bg-secondary">${c.productCount} sản phẩm</span></td>
                        ${isAdmin ? `<td class="text-end">
                            <button class="btn btn-sm btn-outline-primary me-1" onclick="BrandsCategoriesModule.openCategoryModal(${c.id})"><i class="bi bi-pencil"></i></button>
                            <button class="btn btn-sm btn-outline-danger" onclick="BrandsCategoriesModule.deleteCategory(${c.id}, '${App.escapeJs(c.name)}')"><i class="bi bi-trash"></i></button>
                        </td>` : `<td class="d-none"></td>`}
                    </tr>`).join("")
                : `<tr><td colspan="5" class="text-center py-4 text-muted">Chưa có danh mục nào</td></tr>`;
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function openCategoryModal(id = null) {
        const item = id ? categoryCache.find(c => c.id === id) : null;
        document.getElementById("categoryModalTitle").textContent = item ? "Cập nhật danh mục" : "Thêm danh mục mới";
        document.getElementById("categoryId").value = item ? item.id : "";
        document.getElementById("categoryName").value = item ? item.name : "";
        document.getElementById("categoryDesc").value = item ? (item.description || "") : "";
        bootstrap.Modal.getOrCreateInstance(document.getElementById("categoryModal")).show();
    }

    async function saveCategory(event) {
        event.preventDefault();
        const id = document.getElementById("categoryId").value;
        const payload = {
            name: document.getElementById("categoryName").value.trim(),
            description: document.getElementById("categoryDesc").value.trim()
        };
        try {
            await ApiClient.request(id ? `/categories/${id}` : "/categories", {
                method: id ? "PUT" : "POST",
                body: JSON.stringify(payload)
            });
            bootstrap.Modal.getInstance(document.getElementById("categoryModal")).hide();
            ApiClient.showToast(id ? "Cập nhật danh mục thành công!" : "Thêm danh mục mới thành công!");
            loadCategories();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function deleteCategory(id, name) {
        if (!confirm(`Xác nhận xóa mềm danh mục "${name}"?`)) return;
        try {
            const res = await ApiClient.request(`/categories/${id}`, { method: "DELETE" });
            ApiClient.showToast(res.message || "Đã xóa mềm danh mục!");
            loadCategories();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    return { loadBrands, openBrandModal, saveBrand, deleteBrand, loadCategories, openCategoryModal, saveCategory, deleteCategory };
})();
