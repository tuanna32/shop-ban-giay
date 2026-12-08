/**
 * Authentication, Role Permissions & Dashboard KPI — Phụ trách: Vũ Công Tùng (PH63936)
 */
const AuthModule = (() => {
    function toggleAuthMode(mode) {
        const isLogin = mode === "login";
        document.getElementById("loginForm").classList.toggle("d-none", !isLogin);
        document.getElementById("registerForm").classList.toggle("d-none", isLogin);
        document.getElementById("tabLoginBtn").classList.toggle("active", isLogin);
        document.getElementById("tabRegisterBtn").classList.toggle("active", !isLogin);
    }

    function fillDemo(username, password) {
        document.getElementById("loginUsername").value = username;
        document.getElementById("loginPassword").value = password;
    }

    async function handleLogin(event) {
        event.preventDefault();
        const username = document.getElementById("loginUsername").value.trim();
        const password = document.getElementById("loginPassword").value;
        const baseUrl = document.getElementById("apiBaseUrlInput").value.trim();
        if (baseUrl) ApiClient.setBaseUrl(baseUrl);

        const btn = document.getElementById("loginSubmitBtn");
        btn.disabled = true;
        try {
            const user = await ApiClient.request("/auth/login", {
                method: "POST",
                skipAuth: true,
                body: JSON.stringify({ username, password })
            });
            const roles = user.roles || [];
            if (!roles.includes("ROLE_ADMIN") && !roles.includes("ROLE_STAFF")) {
                ApiClient.showToast("Tài khoản Khách hàng (USER) không có quyền truy cập Trang Quản trị!", "danger");
                return;
            }
            ApiClient.setCredentials(username, password, user);
            ApiClient.showToast(`Chào mừng ${user.fullName || user.username} đăng nhập thành công!`);
            App.enterApp(user);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        } finally {
            btn.disabled = false;
        }
    }

    async function handleRegister(event) {
        event.preventDefault();
        const baseUrl = document.getElementById("apiBaseUrlInput").value.trim();
        if (baseUrl) ApiClient.setBaseUrl(baseUrl);

        const payload = {
            username: document.getElementById("regUsername").value.trim(),
            fullName: document.getElementById("regFullName").value.trim(),
            email: document.getElementById("regEmail").value.trim(),
            phone: document.getElementById("regPhone").value.trim(),
            password: document.getElementById("regPassword").value,
            confirmPassword: document.getElementById("regConfirmPassword").value
        };

        try {
            const res = await ApiClient.request("/auth/register", {
                method: "POST",
                skipAuth: true,
                body: JSON.stringify(payload)
            });
            ApiClient.showToast(res.message || "Đăng ký thành công! Vui lòng đăng nhập.");
            document.getElementById("registerForm").reset();
            toggleAuthMode("login");
            fillDemo(payload.username, payload.password);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function handleLogout() {
        ApiClient.clearSession();
        document.getElementById("appSection").classList.add("d-none");
        document.getElementById("authSection").classList.remove("d-none");
        ApiClient.showToast("Đã đăng xuất an toàn!", "warning");
    }

    function applyRolePermissions(user) {
        const isAdmin = !!(user && user.isAdmin);
        document.getElementById("currentUserFullName").textContent = user.fullName || user.username;
        document.getElementById("currentUsername").textContent = `@${user.username}`;
        const badge = document.getElementById("currentUserRoleBadge");
        badge.textContent = isAdmin ? "ADMIN" : "STAFF";
        badge.className = `badge rounded-pill ${isAdmin ? "bg-danger" : "bg-primary"}`;

        document.querySelectorAll(".admin-only").forEach(el => {
            el.classList.toggle("d-none", !isAdmin);
        });
    }

    async function loadDashboard() {
        try {
            const [stats, ordersPage, productsPage] = await Promise.all([
                ApiClient.request("/dashboard/stats"),
                ApiClient.request("/orders?page=0&size=5"),
                ApiClient.request("/products?page=0&pageSize=5&sortBy=newest")
            ]);

            document.getElementById("kpiProducts").textContent = stats.totalProducts ?? 0;
            document.getElementById("kpiBrandCat").textContent = `${stats.totalBrands ?? 0} hãng · ${stats.totalCategories ?? 0} danh mục`;
            document.getElementById("kpiStock").textContent = stats.totalStock ?? 0;
            document.getElementById("kpiOrders").textContent = stats.totalOrders ?? 0;
            document.getElementById("kpiPending").textContent = `${stats.pendingOrders ?? 0} đơn chờ xử lý`;
            document.getElementById("kpiRevenue").textContent = App.formatVnd(stats.totalRevenue);

            const ordBody = document.getElementById("dashRecentOrders");
            const orders = ordersPage.content || [];
            ordBody.innerHTML = orders.length
                ? orders.map(o => `
                    <tr style="cursor:pointer" onclick="OrdersModule.openOrderDetail(${o.id})">
                        <td class="fw-semibold text-primary">${App.escapeHtml(o.orderCode)}</td>
                        <td>${App.escapeHtml(o.customerName)}<br><small class="text-muted">${App.escapeHtml(o.customerPhone)}</small></td>
                        <td>${App.statusBadge(o.status)}</td>
                        <td class="text-end fw-semibold">${App.formatVnd(o.totalAmount)}</td>
                    </tr>`).join("")
                : `<tr><td colspan="4" class="text-center py-4 text-muted">Chưa có đơn hàng nào</td></tr>`;

            const prodList = document.getElementById("dashTopProducts");
            const products = productsPage.content || [];
            prodList.innerHTML = products.length
                ? products.map(p => `
                    <a href="#" class="list-group-item list-group-item-action d-flex align-items-center justify-content-between py-2"
                       onclick="event.preventDefault(); ProductsModule.openProductDetail(${p.id})">
                        <div class="d-flex align-items-center gap-2">
                            <img src="${App.safeImg(p.imageUrl)}" class="product-thumb" alt="">
                            <div>
                                <div class="fw-semibold small">${App.escapeHtml(p.name)}</div>
                                <small class="text-muted">${App.escapeHtml(p.brandName)} · Tồn: ${p.totalStock}</small>
                            </div>
                        </div>
                        <span class="fw-bold text-danger small">${App.formatVnd(p.minPrice)}</span>
                    </a>`).join("")
                : `<div class="p-4 text-center text-muted small">Chưa có sản phẩm nào</div>`;
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    return { toggleAuthMode, fillDemo, handleLogin, handleRegister, handleLogout, applyRolePermissions, loadDashboard };
})();
