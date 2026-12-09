/**
 * API Client & Session Storage — Phụ trách: Vũ Công Tùng (PH63936)
 * Kết nối Frontend độc lập tới Spring Boot REST API (/api/**) bằng HTTP Basic Auth + CORS.
 */
const ApiClient = (() => {
    const STORAGE_AUTH = "shoestore_basic_auth";
    const STORAGE_USER = "shoestore_user";
    const STORAGE_BASE = "shoestore_api_base";

    function getBaseUrl() {
        return (localStorage.getItem(STORAGE_BASE) || "http://localhost:8080/api").replace(/\/+$/, "");
    }

    function setBaseUrl(url) {
        localStorage.setItem(STORAGE_BASE, url.trim().replace(/\/+$/, ""));
    }

    function setCredentials(username, password, userPayload) {
        const token = btoa(unescape(encodeURIComponent(`${username}:${password}`)));
        localStorage.setItem(STORAGE_AUTH, token);
        localStorage.setItem(STORAGE_USER, JSON.stringify(userPayload));
    }

    function getAuthToken() {
        return localStorage.getItem(STORAGE_AUTH);
    }

    function getUser() {
        try {
            return JSON.parse(localStorage.getItem(STORAGE_USER) || "null");
        } catch {
            return null;
        }
    }

    function clearSession() {
        localStorage.removeItem(STORAGE_AUTH);
        localStorage.removeItem(STORAGE_USER);
    }

    async function request(path, options = {}) {
        const headers = Object.assign({ "Accept": "application/json" }, options.headers || {});
        if (options.body && !(options.body instanceof FormData)) {
            headers["Content-Type"] = "application/json";
        }
        const token = getAuthToken();
        if (token && !options.skipAuth) {
            headers["Authorization"] = `Basic ${token}`;
        }

        let res;
        try {
            res = await fetch(`${getBaseUrl()}${path}`, { credentials: "omit", ...options, headers });
        } catch (err) {
            throw new Error("Không thể kết nối Backend API (" + getBaseUrl() + "). Hãy chắc chắn Spring Boot đang chạy ở cổng 8080!");
        }

        const text = await res.text();
        let data = null;
        try {
            data = text ? JSON.parse(text) : null;
        } catch {
            data = { message: text };
        }

        if (!res.ok) {
            const msg = (data && (data.error || data.message)) || `Lỗi HTTP ${res.status}`;
            if (res.status === 401 && !options.skipAuth) {
                clearSession();
            }
            throw new Error(msg);
        }
        return data;
    }

    function showToast(message, type = "success") {
        const container = document.getElementById("toastContainer");
        const bg = type === "danger" ? "text-bg-danger" : (type === "warning" ? "text-bg-warning" : "text-bg-success");
        const icon = type === "danger" ? "bi-exclamation-triangle-fill" : "bi-check-circle-fill";
        const el = document.createElement("div");
        el.className = `toast align-items-center ${bg} border-0 shadow`;
        el.setAttribute("role", "alert");
        el.innerHTML = `
            <div class="d-flex">
                <div class="toast-body"><i class="bi ${icon} me-2"></i>${App.escapeHtml(message)}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
            </div>`;
        container.appendChild(el);
        const toast = new bootstrap.Toast(el, { delay: 3500 });
        toast.show();
        el.addEventListener("hidden.bs.toast", () => el.remove());
    }

    return {
        getBaseUrl, setBaseUrl, setCredentials, getAuthToken, getUser, clearSession, request, showToast
    };
})();
