/**
 * Core App Router & Formatting Utilities — Phụ trách: Võ Văn Nam (PH72639)
 */
const App = (() => {
    const TITLES = {
        dashboard: "Tổng quan hệ thống (KPI)",
        products: "Quản lý Sản phẩm & Kho giày",
        brands: "Quản lý Hãng giày (Brands)",
        categories: "Quản lý Danh mục (Categories)",
        orders: "Quản lý Đơn hàng & Tồn kho",
        staff: "Quản lý nhân viên",
        customers: "Quản lý khách hàng"
    };

    function escapeHtml(str) {
        return String(str ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    function escapeJs(str) {
        return String(str ?? "").replace(/\\/g, "\\\\").replace(/'/g, "\\'");
    }

    function formatVnd(amount) {
        if (amount === null || amount === undefined || isNaN(Number(amount))) return "0 đ";
        return Number(amount).toLocaleString("vi-VN") + " đ";
    }

    function safeImg(url) {
        if (url && /^https?:\/\//i.test(url)) return url;
        return "data:image/svg+xml;utf8," + encodeURIComponent(
            `<svg xmlns="http://www.w3.org/2000/svg" width="80" height="80" viewBox="0 0 80 80">
                <rect width="80" height="80" fill="#e2e8f0"/>
                <text x="50%" y="54%" dominant-baseline="middle" text-anchor="middle" fill="#64748b" font-size="11" font-family="sans-serif">SHOE</text>
            </svg>`
        );
    }

    function statusBadge(status) {
        const map = {
            PENDING: `<span class="badge bg-warning text-dark">Chờ xác nhận</span>`,
            CONFIRMED: `<span class="badge bg-info text-dark">Đã xác nhận</span>`,
            COMPLETED: `<span class="badge bg-success">Hoàn thành</span>`,
            CANCELLED: `<span class="badge bg-danger">Đã hủy</span>`
        };
        return map[status] || `<span class="badge bg-secondary">${escapeHtml(status)}</span>`;
    }

    function renderPagination(containerId, currentPage, totalPages, callbackName) {
        const ul = document.getElementById(containerId);
        if (!ul || totalPages <= 1) {
            if (ul) ul.innerHTML = "";
            return;
        }
        let html = `<li class="page-item ${currentPage === 0 ? "disabled" : ""}">
            <a class="page-link" href="#" onclick="event.preventDefault(); ${callbackName}(${currentPage - 1})">&laquo;</a></li>`;
        for (let i = 0; i < totalPages; i++) {
            html += `<li class="page-item ${i === currentPage ? "active" : ""}">
                <a class="page-link" href="#" onclick="event.preventDefault(); ${callbackName}(${i})">${i + 1}</a></li>`;
        }
        html += `<li class="page-item ${currentPage >= totalPages - 1 ? "disabled" : ""}">
            <a class="page-link" href="#" onclick="event.preventDefault(); ${callbackName}(${currentPage + 1})">&raquo;</a></li>`;
        ul.innerHTML = html;
    }

    function switchTab(tab, event) {
        if (event) event.preventDefault();
        document.querySelectorAll(".view-section").forEach(s => s.classList.add("d-none"));
        document.getElementById(`view-${["staff", "customers"].includes(tab) ? "accounts" : tab}`)?.classList.remove("d-none");
        document.querySelectorAll(".sidebar .nav-link").forEach(a => {
            a.classList.toggle("active", a.dataset.tab === tab);
        });
        document.getElementById("pageTitle").textContent = TITLES[tab] || "ShoeStore";
        document.getElementById("sidebar").classList.remove("open");

        if (tab === "dashboard") AuthModule.loadDashboard();
        if (tab === "products") {
            ProductsModule.loadFilterMeta().then(() => ProductsModule.loadProducts(0));
        }
        if (tab === "brands") BrandsCategoriesModule.loadBrands();
        if (tab === "categories") BrandsCategoriesModule.loadCategories();
        if (tab === "staff" || tab === "customers") AccountsModule.open(tab);
        if (tab === "orders") OrdersModule.loadOrders(0);
    }

    function enterApp(user) {
        document.getElementById("authSection").classList.add("d-none");
        document.getElementById("appSection").classList.remove("d-none");
        const host = ApiClient.getBaseUrl().replace(/^https?:\/\//, "").replace(/\/api$/, "");
        document.getElementById("sidebarApiHost").textContent = host;
        AuthModule.applyRolePermissions(user);
        switchTab("dashboard");
    }

    async function bootstrapApp() {
        document.getElementById("apiBaseUrlInput").value = ApiClient.getBaseUrl();
        if (ApiClient.getAuthToken()) {
            try {
                const me = await ApiClient.request("/auth/me");
                localStorage.setItem("shoestore_user", JSON.stringify(me));
                enterApp(me);
                return;
            } catch {
                ApiClient.clearSession();
            }
        }
        document.getElementById("authSection").classList.remove("d-none");
        document.getElementById("appSection").classList.add("d-none");
    }

    document.addEventListener("DOMContentLoaded", bootstrapApp);

    return { escapeHtml, escapeJs, formatVnd, safeImg, statusBadge, renderPagination, switchTab, enterApp };
})();
