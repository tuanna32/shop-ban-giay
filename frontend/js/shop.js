/**
 * ShoeStore — Trang Khách Hàng (Shop + Giỏ hàng + Thanh toán kết nối SQL Server)
 * Yêu cầu đăng nhập User trước khi xem sản phẩm & đặt hàng; không chứa link chuyển sang Admin.
 */
const ShopApp = (() => {
    const IS_SPRING_ORIGIN = window.location.origin.startsWith("http://localhost:8080")
        || window.location.origin.startsWith("http://127.0.0.1:8080");
    const ORIGIN_API = IS_SPRING_ORIGIN ? "" : "http://localhost:8080";
    const API_PUBLIC = `${ORIGIN_API}/api/public`;
    const API_AUTH = `${ORIGIN_API}/api/auth`;
    const CART_KEY = "shoestore_shop_cart_v1";
    const AUTH_KEY = "shoestore_shop_auth_v1";
    const USER_KEY = "shoestore_shop_user_v1";

    let activeCategoryId = "";
    let activeSort = "newest";
    let currentPage = 0;
    let currentDetail = null;
    let selectedVariant = null;
    let cart = loadCart();

    function escapeHtml(s) {
        return String(s ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    function formatVnd(val) {
        if (val === null || val === undefined || isNaN(Number(val))) return "0 đ";
        return Number(val).toLocaleString("vi-VN") + " đ";
    }

    function safeImg(url) {
        if (url && /^https?:\/\//i.test(url)) return url;
        return "data:image/svg+xml;utf8," + encodeURIComponent(
            `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="300" viewBox="0 0 400 300">
                <rect width="400" height="300" fill="#e2e8f0"/>
                <text x="50%" y="52%" dominant-baseline="middle" text-anchor="middle" fill="#64748b" font-size="22" font-family="sans-serif" font-weight="bold">SHOESTORE</text>
            </svg>`
        );
    }

    function loadCart() {
        try {
            const parsed = JSON.parse(localStorage.getItem(CART_KEY) || "[]");
            return Array.isArray(parsed) ? parsed : [];
        } catch {
            return [];
        }
    }

    function saveCart() {
        localStorage.setItem(CART_KEY, JSON.stringify(cart));
        updateCartBadges();
    }

    function totalCartQty() {
        return cart.reduce((sum, item) => sum + item.quantity, 0);
    }

    function totalCartAmount() {
        return cart.reduce((sum, item) => sum + item.price * item.quantity, 0);
    }

    function updateCartBadges() {
        const qty = totalCartQty();
        const navBadge = document.getElementById("navCartCount");
        const heroCartText = document.getElementById("heroCartCount");
        if (navBadge) navBadge.textContent = qty;
        if (heroCartText) heroCartText.textContent = qty;
    }

    function showToast(msg, type = "success") {
        const box = document.getElementById("shopToastContainer");
        if (!box) return;
        const bg = type === "danger" ? "text-bg-danger" : (type === "warning" ? "text-bg-warning" : "text-bg-success");
        const icon = type === "danger" ? "bi-exclamation-triangle-fill" : "bi-check-circle-fill";
        const el = document.createElement("div");
        el.className = `toast align-items-center ${bg} border-0 shadow`;
        el.innerHTML = `
            <div class="d-flex">
                <div class="toast-body"><i class="bi ${icon} me-2"></i>${escapeHtml(msg)}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
            </div>`;
        box.appendChild(el);
        const toast = new bootstrap.Toast(el, { delay: 3200 });
        toast.show();
        el.addEventListener("hidden.bs.toast", () => el.remove());
    }

    async function apiFetch(baseUrl, path, options = {}) {
        const headers = Object.assign({ "Accept": "application/json" }, options.headers || {});
        if (options.body) headers["Content-Type"] = "application/json";
        if (!IS_SPRING_ORIGIN && !options.skipAuth) {
            const token = localStorage.getItem(AUTH_KEY);
            if (token) headers["Authorization"] = `Basic ${token}`;
        }

        let res;
        try {
            res = await fetch(`${baseUrl}${path}`, {
                ...options,
                headers,
                credentials: IS_SPRING_ORIGIN ? "same-origin" : "omit"
            });
        } catch {
            throw new Error("Không kết nối được Backend Spring Boot (http://localhost:8080). Hãy chắc chắn ShoeStoreApplication đang chạy!");
        }
        const txt = await res.text();
        let data = null;
        try { data = txt ? JSON.parse(txt) : null; } catch { data = { error: txt }; }
        if (!res.ok) {
            if (res.status === 401 && !options.skipAuth) {
                if (IS_SPRING_ORIGIN) {
                    window.location.href = "/login";
                    return;
                } else {
                    localStorage.removeItem(AUTH_KEY);
                    localStorage.removeItem(USER_KEY);
                    showAuthGate();
                }
            }
            throw new Error((data && (data.error || data.message)) || `Lỗi HTTP ${res.status}`);
        }
        return data;
    }

    // ===== Standalone Auth Gate Methods =====
    function showAuthGate() {
        document.getElementById("shopAuthGate")?.classList.remove("d-none");
        document.getElementById("shopMainApp")?.classList.add("d-none");
    }

    function showShopApp(user) {
        document.getElementById("shopAuthGate")?.classList.add("d-none");
        document.getElementById("shopMainApp")?.classList.remove("d-none");
        document.getElementById("shopOrdersButton")?.classList.toggle("d-none", !user?.roles?.includes("ROLE_USER"));
        const label = document.getElementById("shopUserNameLabel");
        if (label && user) label.textContent = user.username || user.fullName || "user";
        updateCartBadges();
        loadFilters();
        loadProducts(0);
    }

    function toggleAuthMode(mode) {
        const isLogin = mode === "login";
        document.getElementById("shopLoginForm")?.classList.toggle("d-none", !isLogin);
        document.getElementById("shopRegisterForm")?.classList.toggle("d-none", isLogin);
        document.getElementById("shopTabLogin")?.classList.toggle("active", isLogin);
        document.getElementById("shopTabRegister")?.classList.toggle("active", !isLogin);
    }

    function fillUserDemo() {
        const u = document.getElementById("shopLoginUser");
        const p = document.getElementById("shopLoginPass");
        if (u) u.value = "user";
        if (p) p.value = "123456";
    }

    async function handleLogin(event) {
        event.preventDefault();
        const username = document.getElementById("shopLoginUser").value.trim();
        const password = document.getElementById("shopLoginPass").value;
        const btn = document.getElementById("shopLoginBtn");
        btn.disabled = true;
        try {
            const user = await apiFetch(API_AUTH, "/login", {
                method: "POST",
                skipAuth: true,
                body: JSON.stringify({ username, password })
            });
            const token = btoa(unescape(encodeURIComponent(`${username}:${password}`)));
            localStorage.setItem(AUTH_KEY, token);
            localStorage.setItem(USER_KEY, JSON.stringify(user));
            showToast(`Chào mừng ${user.fullName || user.username} đến với ShoeStore!`);
            showShopApp(user);
        } catch (err) {
            showToast(err.message, "danger");
        } finally {
            btn.disabled = false;
        }
    }

    async function handleRegisterUser(event) {
        event.preventDefault();
        const payload = {
            username: document.getElementById("shopRegUser").value.trim(),
            fullName: document.getElementById("shopRegName").value.trim(),
            email: document.getElementById("shopRegEmail").value.trim(),
            phone: document.getElementById("shopRegPhone").value.trim(),
            password: document.getElementById("shopRegPass").value,
            confirmPassword: document.getElementById("shopRegConfirm").value
        };
        try {
            const res = await apiFetch(API_AUTH, "/register-user", {
                method: "POST",
                skipAuth: true,
                body: JSON.stringify(payload)
            });
            showToast(res.message || "Đăng ký tài khoản thành công! Vui lòng đăng nhập.");
            document.getElementById("shopRegisterForm").reset();
            toggleAuthMode("login");
            document.getElementById("shopLoginUser").value = payload.username;
            document.getElementById("shopLoginPass").value = payload.password;
        } catch (err) {
            showToast(err.message, "danger");
        }
    }

    function handleLogout() {
        localStorage.removeItem(AUTH_KEY);
        localStorage.removeItem(USER_KEY);
        showToast("Đã đăng xuất!", "warning");
        showAuthGate();
    }

    // ===== Catalog, Cart & Checkout =====
    async function loadFilters() {
        try {
            const meta = await apiFetch(API_PUBLIC, "/filters");
            const container = document.getElementById("categoryPills");
            const cats = meta.categories || [];
            container.innerHTML = `
                <span class="text-muted small fw-semibold me-1"><i class="bi bi-funnel me-1"></i>Danh mục:</span>
                <button type="button" class="cat-pill ${activeCategoryId === "" ? "active" : ""}" onclick="ShopApp.selectCategory('')">Tất cả</button>
                ${cats.map(c => `
                    <button type="button" class="cat-pill ${String(activeCategoryId) === String(c.id) ? "active" : ""}"
                            onclick="ShopApp.selectCategory('${c.id}')">${escapeHtml(c.name)}</button>
                `).join("")}`;
        } catch (err) {
            showToast(err.message, "danger");
        }
    }

    function selectCategory(catId) {
        activeCategoryId = catId;
        loadFilters();
        loadProducts(0);
    }

    function changeSort(val) {
        activeSort = val;
        loadProducts(0);
    }

    function searchSubmit(event) {
        event.preventDefault();
        loadProducts(0);
    }

    async function loadProducts(page = 0) {
        currentPage = page;
        const grid = document.getElementById("productGrid");
        grid.innerHTML = `<div class="col-12 text-center py-5 text-muted"><div class="spinner-border text-danger mb-2"></div><div>Đang tải bộ sưu tập giày...</div></div>`;

        const params = new URLSearchParams({ page, pageSize: 12, sortBy: activeSort });
        const kw = document.getElementById("shopSearchInput")?.value?.trim();
        if (kw) params.set("keyword", kw);
        if (activeCategoryId) params.set("categoryId", activeCategoryId);

        try {
            const data = await apiFetch(API_PUBLIC, `/products?${params.toString()}`);
            const items = data.content || [];
            document.getElementById("productCountLabel").innerHTML = `Hiển thị <strong>${items.length}</strong> / ${data.totalElements || 0} sản phẩm`;

            if (!items.length) {
                grid.innerHTML = `
                    <div class="col-12 text-center py-5">
                        <i class="bi bi-search fs-1 text-muted"></i>
                        <h6 class="mt-2 fw-bold">Không tìm thấy mẫu giày phù hợp</h6>
                        <p class="text-muted small">Hãy thử từ khóa khác hoặc bấm chọn "Tất cả" danh mục.</p>
                        <button class="btn btn-outline-danger btn-sm" onclick="ShopApp.resetFilters()">Xem tất cả sản phẩm</button>
                    </div>`;
                document.getElementById("shopPagination").innerHTML = "";
                return;
            }

            grid.innerHTML = items.map(p => {
                const inStock = (p.totalStock || 0) > 0;
                const sizesPreview = (p.sizes || []).slice(0, 4).map(s => `<span class="size-chip">${escapeHtml(s)}</span>`).join(" ");
                const moreSizes = (p.sizes || []).length > 4 ? `<span class="size-chip">+${p.sizes.length - 4}</span>` : "";
                return `
                <div class="col">
                    <div class="sh-product-card">
                        <div class="sh-product-img-wrap" style="cursor:pointer" onclick="ShopApp.openProductModal(${p.id})">
                            <img src="${safeImg(p.imageUrl)}" alt="${escapeHtml(p.name)}" loading="lazy">
                            <span class="sh-brand-tag">${escapeHtml(p.brandName)}</span>
                            <span class="sh-stock-tag ${inStock ? "bg-success text-white" : "bg-secondary text-white"}">
                                ${inStock ? `Còn ${p.totalStock} đôi` : "Hết hàng"}
                            </span>
                        </div>
                        <div class="p-3 d-flex flex-column flex-grow-1">
                            <div class="text-muted small mb-1">${escapeHtml(p.categoryName)}</div>
                            <h6 class="fw-bold mb-2 text-dark" style="cursor:pointer" onclick="ShopApp.openProductModal(${p.id})">
                                ${escapeHtml(p.name)}
                            </h6>
                            <div class="d-flex flex-wrap gap-1 mb-3">${sizesPreview} ${moreSizes}</div>
                            <div class="mt-auto">
                                <div class="sh-price mb-2">${formatVnd(p.minPrice)}</div>
                                <div class="d-grid">
                                    <button class="btn ${inStock ? "btn-danger" : "btn-secondary"} btn-sm fw-semibold"
                                            ${inStock ? "" : "disabled"}
                                            onclick="ShopApp.openProductModal(${p.id})">
                                        <i class="bi bi-bag-plus me-1"></i>${inStock ? "Chọn Size & Mua ngay" : "Tạm hết hàng"}
                                    </button>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>`;
            }).join("");

            renderPagination(data.number || 0, data.totalPages || 0);
        } catch (err) {
            grid.innerHTML = `<div class="col-12"><div class="alert alert-danger">${escapeHtml(err.message)}</div></div>`;
        }
    }

    function renderPagination(current, total) {
        const ul = document.getElementById("shopPagination");
        if (!ul || total <= 1) { if (ul) ul.innerHTML = ""; return; }
        let html = `<li class="page-item ${current === 0 ? "disabled" : ""}"><a class="page-link" href="#" onclick="event.preventDefault(); ShopApp.loadProducts(${current - 1})">&laquo;</a></li>`;
        for (let i = 0; i < total; i++) {
            html += `<li class="page-item ${i === current ? "active" : ""}"><a class="page-link" href="#" onclick="event.preventDefault(); ShopApp.loadProducts(${i})">${i + 1}</a></li>`;
        }
        html += `<li class="page-item ${current >= total - 1 ? "disabled" : ""}"><a class="page-link" href="#" onclick="event.preventDefault(); ShopApp.loadProducts(${current + 1})">&raquo;</a></li>`;
        ul.innerHTML = html;
    }

    function resetFilters() {
        document.getElementById("shopSearchInput").value = "";
        activeCategoryId = "";
        activeSort = "newest";
        document.getElementById("shopSortSelect").value = "newest";
        loadFilters();
        loadProducts(0);
    }

    async function openProductModal(productId) {
        try {
            currentDetail = await apiFetch(API_PUBLIC, `/products/${productId}`);
            selectedVariant = null;
            const p = currentDetail;

            document.getElementById("modalProdImg").src = safeImg(p.imageUrl);
            document.getElementById("modalProdBrand").textContent = p.brandName;
            document.getElementById("modalProdCat").textContent = p.categoryName;
            document.getElementById("modalProdName").textContent = p.name;
            document.getElementById("modalProdSku").textContent = `SKU: ${p.sku}`;
            document.getElementById("modalProdDesc").textContent = p.description || "Sản phẩm giày chính hãng phân phối bởi ShoeStore.";
            document.getElementById("modalProdQty").value = 1;

            const variants = p.variants || [];
            const firstAvailable = variants.find(v => (v.stockQuantity || 0) > 0);
            if (firstAvailable) selectedVariant = firstAvailable;

            renderVariantOptions(variants);
            updateSelectedVariantDisplay();
            bootstrap.Modal.getOrCreateInstance(document.getElementById("productDetailModal")).show();
        } catch (err) {
            showToast(err.message, "danger");
        }
    }

    function renderVariantOptions(variants) {
        const box = document.getElementById("modalVariantsList");
        if (!variants.length) {
            box.innerHTML = `<div class="text-muted small">Sản phẩm hiện chưa có biến thể nào.</div>`;
            return;
        }
        box.innerHTML = variants.map(v => {
            const out = (v.stockQuantity || 0) <= 0;
            const isSel = selectedVariant && selectedVariant.id === v.id;
            return `
            <div class="variant-option ${isSel ? "selected" : ""} ${out ? "out-of-stock" : ""}"
                 onclick="${out ? "" : `ShopApp.pickVariant(${v.id})`}">
                <div class="fw-bold small">Size ${escapeHtml(v.size)} · ${escapeHtml(v.color)}</div>
                <div class="d-flex justify-content-between gap-2 small">
                    <span class="text-danger fw-semibold">${formatVnd(v.price)}</span>
                    <span class="${out ? "text-danger" : "text-muted"}">${out ? "Hết" : `Còn ${v.stockQuantity}`}</span>
                </div>
            </div>`;
        }).join("");
    }

    function pickVariant(variantId) {
        selectedVariant = (currentDetail?.variants || []).find(v => v.id === variantId) || null;
        renderVariantOptions(currentDetail?.variants || []);
        updateSelectedVariantDisplay();
    }

    function updateSelectedVariantDisplay() {
        const priceEl = document.getElementById("modalSelectedPrice");
        const stockEl = document.getElementById("modalSelectedStock");
        const addBtn = document.getElementById("modalAddToCartBtn");
        const qtyInput = document.getElementById("modalProdQty");

        if (!selectedVariant) {
            priceEl.textContent = formatVnd(currentDetail?.minPrice);
            stockEl.textContent = "Hết hàng";
            addBtn.disabled = true;
            return;
        }
        priceEl.textContent = formatVnd(selectedVariant.price);
        stockEl.textContent = `Còn ${selectedVariant.stockQuantity} đôi trong kho`;
        qtyInput.max = selectedVariant.stockQuantity;
        if (Number(qtyInput.value) > selectedVariant.stockQuantity) qtyInput.value = selectedVariant.stockQuantity;
        addBtn.disabled = selectedVariant.stockQuantity <= 0;
    }

    function addToCartFromModal() {
        if (!currentDetail || !selectedVariant) return;
        const qty = Math.max(1, Number(document.getElementById("modalProdQty").value || 1));
        const existing = cart.find(x => x.variantId === selectedVariant.id);
        const newQty = (existing ? existing.quantity : 0) + qty;

        if (newQty > selectedVariant.stockQuantity) {
            return showToast(`Chỉ còn tối đa ${selectedVariant.stockQuantity} đôi trong kho!`, "warning");
        }

        if (existing) {
            existing.quantity = newQty;
        } else {
            cart.push({
                variantId: selectedVariant.id,
                productId: currentDetail.id,
                productName: currentDetail.name,
                imageUrl: currentDetail.imageUrl,
                size: selectedVariant.size,
                color: selectedVariant.color,
                price: Number(selectedVariant.price),
                maxStock: selectedVariant.stockQuantity,
                quantity: qty
            });
        }
        saveCart();
        bootstrap.Modal.getInstance(document.getElementById("productDetailModal")).hide();
        showToast(`Đã thêm "${currentDetail.name}" (Size ${selectedVariant.size}) vào giỏ hàng!`);
    }

    function openCart() {
        renderCartDrawer();
        bootstrap.Offcanvas.getOrCreateInstance(document.getElementById("cartOffcanvas")).show();
    }

    function renderCartDrawer() {
        const body = document.getElementById("cartItemsList");
        const footerTotal = document.getElementById("cartTotalPrice");
        const checkoutBtn = document.getElementById("btnProceedCheckout");

        footerTotal.textContent = formatVnd(totalCartAmount());
        checkoutBtn.disabled = cart.length === 0;

        if (!cart.length) {
            body.innerHTML = `
                <div class="text-center py-5 text-muted">
                    <i class="bi bi-bag-x fs-1"></i>
                    <p class="mt-2 mb-0">Giỏ hàng của bạn đang trống.</p>
                </div>`;
            return;
        }

        body.innerHTML = cart.map(item => `
            <div class="d-flex gap-3 align-items-center border-bottom pb-3 mb-3">
                <img src="${safeImg(item.imageUrl)}" class="rounded-3 border" style="width:68px;height:68px;object-fit:cover;" alt="">
                <div class="flex-grow-1">
                    <div class="fw-bold small">${escapeHtml(item.productName)}</div>
                    <div class="text-muted" style="font-size:12px;">Size ${escapeHtml(item.size)} · ${escapeHtml(item.color)}</div>
                    <div class="text-danger fw-bold small mt-1">${formatVnd(item.price)}</div>
                    <div class="d-flex align-items-center gap-2 mt-2">
                        <button class="btn btn-outline-secondary btn-sm py-0 px-2" onclick="ShopApp.updateCartQty(${item.variantId}, -1)">-</button>
                        <span class="fw-semibold small">${item.quantity}</span>
                        <button class="btn btn-outline-secondary btn-sm py-0 px-2" onclick="ShopApp.updateCartQty(${item.variantId}, 1)">+</button>
                        <button class="btn btn-link text-danger btn-sm ms-auto p-0" onclick="ShopApp.removeCartItem(${item.variantId})"><i class="bi bi-trash"></i></button>
                    </div>
                </div>
            </div>`).join("");
    }

    function updateCartQty(variantId, delta) {
        const item = cart.find(x => x.variantId === variantId);
        if (!item) return;
        const next = item.quantity + delta;
        if (next <= 0) {
            cart = cart.filter(x => x.variantId !== variantId);
        } else if (next > item.maxStock) {
            showToast(`Kho chỉ còn tối đa ${item.maxStock} đôi!`, "warning");
            return;
        } else {
            item.quantity = next;
        }
        saveCart();
        renderCartDrawer();
    }

    function removeCartItem(variantId) {
        cart = cart.filter(x => x.variantId !== variantId);
        saveCart();
        renderCartDrawer();
    }

    function openCheckout() {
        if (!cart.length) {
            showToast("Giỏ hàng đang trống! Hãy chọn ít nhất 1 đôi giày trước khi thanh toán.", "warning");
            return;
        }
        const off = bootstrap.Offcanvas.getInstance(document.getElementById("cartOffcanvas"));
        if (off) off.hide();

        const summary = document.getElementById("checkoutSummaryList");
        summary.innerHTML = cart.map(it => `
            <div class="d-flex justify-content-between align-items-center small py-1 border-bottom">
                <div><strong>${escapeHtml(it.productName)}</strong> <span class="text-muted">(Size ${escapeHtml(it.size)} · ${escapeHtml(it.color)}) × ${it.quantity}</span></div>
                <span class="fw-semibold text-danger">${formatVnd(it.price * it.quantity)}</span>
            </div>`).join("");
        document.getElementById("checkoutTotalAmount").textContent = formatVnd(totalCartAmount());

        bootstrap.Modal.getOrCreateInstance(document.getElementById("checkoutModal")).show();
    }

    async function submitCheckout(event) {
        event.preventDefault();
        if (!cart.length) return;

        const btn = document.getElementById("btnConfirmOrder");
        btn.disabled = true;
        const payload = {
            customerName: document.getElementById("chkName").value.trim(),
            customerPhone: document.getElementById("chkPhone").value.trim(),
            shippingAddress: document.getElementById("chkAddress").value.trim(),
            note: document.getElementById("chkNote").value.trim(),
            items: cart.map(it => ({ productVariantId: it.variantId, quantity: it.quantity }))
        };

        try {
            const res = await apiFetch(API_PUBLIC, "/orders", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            cart = [];
            saveCart();
            document.getElementById("checkoutForm").reset();
            bootstrap.Modal.getInstance(document.getElementById("checkoutModal")).hide();

            document.getElementById("successOrderCode").textContent = res.orderCode || ("#" + res.id);
            document.getElementById("successOrderTotal").textContent = formatVnd(res.totalAmount);
            bootstrap.Modal.getOrCreateInstance(document.getElementById("orderSuccessModal")).show();
            loadProducts(currentPage);
        } catch (err) {
            showToast(err.message, "danger");
        } finally {
            btn.disabled = false;
        }
    }

    let orderPage = 0;
    let historyRequest = 0;

    async function loadOrderHistory(page) {
        const request = ++historyRequest;
        const message = document.getElementById("shopOrdersMessage");
        const table = document.getElementById("shopOrdersTable");
        const rows = document.getElementById("shopOrdersRows");
        const pager = document.getElementById("shopOrdersPager");
        const statuses = {
            PENDING: "Chờ xác nhận", CONFIRMED: "Đã xác nhận",
            COMPLETED: "Hoàn thành", CANCELLED: "Đã hủy"
        };
        table.classList.add("d-none");
        pager.classList.add("d-none");
        rows.replaceChildren();
        message.textContent = "Đang tải đơn hàng…";
        try {
            const result = await apiFetch(API_PUBLIC, `/orders/mine?page=${page}`);
            if (!result || request !== historyRequest) return;
            if (!result.content.length && page > 0 && result.totalPages <= page) {
                await loadOrderHistory(Math.max(0, result.totalPages - 1));
                return;
            }
            orderPage = result.number;
            message.textContent = result.content.length ? "" : "Bạn chưa có đơn hàng.";
            for (const order of result.content) {
                const row = rows.insertRow();
                row.insertCell().textContent = order.orderCode;
                row.insertCell().textContent = order.createdAt
                    ? new Date(order.createdAt).toLocaleDateString("vi-VN") : "—";
                row.insertCell().textContent = statuses[order.status] || order.status;
                const total = row.insertCell();
                total.className = "text-end text-nowrap fw-semibold";
                total.textContent = formatVnd(order.totalAmount);
            }
            table.classList.toggle("d-none", !result.content.length);
            pager.classList.toggle("d-none", result.totalPages <= 1);
            document.getElementById("shopOrdersPage").textContent = `Trang ${orderPage + 1} / ${result.totalPages}`;
            document.getElementById("shopOrdersPrev").disabled = result.first;
            document.getElementById("shopOrdersNext").disabled = result.last;
        } catch (error) {
            if (request === historyRequest) message.textContent = error.message;
        }
    }

    function openOrderHistory() {
        bootstrap.Modal.getOrCreateInstance(document.getElementById("shopOrdersModal")).show();
        loadOrderHistory(0);
    }

    function changeOrderPage(delta) {
        loadOrderHistory(Math.max(0, orderPage + delta));
    }


    async function init() {
        updateCartBadges();
        if (IS_SPRING_ORIGIN) {
            loadFilters();
            loadProducts(0);
            return;
        }
        // Standalone mode: require login before showing Shop
        const token = localStorage.getItem(AUTH_KEY);
        if (token) {
            try {
                const me = await apiFetch(API_AUTH, "/me");
                localStorage.setItem(USER_KEY, JSON.stringify(me));
                showShopApp(me);
                return;
            } catch {
                localStorage.removeItem(AUTH_KEY);
                localStorage.removeItem(USER_KEY);
            }
        }
        showAuthGate();
    }

    document.addEventListener("DOMContentLoaded", init);

    return {
        toggleAuthMode, fillUserDemo, handleLogin, handleRegisterUser, handleLogout,
        selectCategory, changeSort, searchSubmit, loadProducts, resetFilters,
        openProductModal, pickVariant, addToCartFromModal,
        openCart, updateCartQty, removeCartItem, openCheckout, submitCheckout,
        openOrderHistory, changeOrderPage
    };
})();
