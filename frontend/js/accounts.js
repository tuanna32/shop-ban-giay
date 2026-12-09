const AccountsModule = (() => {
    const element = id => document.getElementById(id);
    const labels = { staff: "Nhân viên", customers: "Khách hàng" };
    const dateFormat = new Intl.DateTimeFormat("vi-VN");
    let group = "customers";
    let page = 0;
    let requestId = 0;
    let editing = null;
    let saving = false;

    function renderRows(rows) {
        const escape = App.escapeHtml;
        const isAdmin = ApiClient.getUser()?.isAdmin;
        const container = element("accountRows");
        for (const account of rows) {
            const row = container.insertRow();
            const date = account.createdAt ? new Date(account.createdAt) : null;
            row.innerHTML = `
                <td><div class="account-identity"><span class="account-avatar" aria-hidden="true">${escape(account.username.slice(0, 1).toUpperCase())}</span><div><div class="fw-semibold">${escape(account.fullName)}</div>
                    <small class="text-muted">@${escape(account.username)}</small></div></div></td>
                <td><div>${escape(account.email)}</div>
                    <small class="text-muted">${escape(account.phone || "—")}</small></td>
                <td><span class="account-status ${account.enabled ? "account-status-active" : "account-status-locked"}">
                    ${account.enabled ? "Đang hoạt động" : "Đã khóa"}</span></td>
                <td class="text-nowrap">${date && Number.isFinite(date.getTime()) ? dateFormat.format(date) : "—"}</td>`;
            if (isAdmin) {
                const cell = row.insertCell();
                cell.className = "text-end";
                const button = document.createElement("button");
                button.type = "button";
                button.className = "btn btn-sm account-edit text-nowrap me-1";
                button.textContent = "Chỉnh sửa";
                button.setAttribute("aria-label", `Chỉnh sửa ${account.fullName}`);
                button.addEventListener("click", () => showEditor(account));
                const remove = document.createElement("button");
                remove.type = "button";
                remove.className = "btn btn-sm account-delete text-nowrap";
                remove.textContent = "Xóa";
                remove.setAttribute("aria-label", `Xóa ${account.fullName}`);
                remove.addEventListener("click", () => deleteAccount(account));
                cell.append(button, remove);
            }
        }
    }

    async function load(targetPage = 0) {
        const activeRequest = ++requestId;
        const params = new URLSearchParams({ page: targetPage, query: element("accountQuery").value.trim() });
        const status = element("accountStatus").value;
        if (status) params.set("enabled", status);

        const feedback = element("accountFeedback");
        element("accountRows").replaceChildren();
        element("accountCount").textContent = "";
        element("accountPager").classList.add("d-none");
        feedback.className = "small mb-2 text-muted";
        feedback.textContent = "Đang tải tài khoản…";

        try {
            const result = await ApiClient.request(`/accounts/${group}?${params}`);
            if (activeRequest !== requestId) return;
            if (targetPage >= result.totalPages && targetPage > 0) {
                await load(Math.max(0, result.totalPages - 1));
                return;
            }
            page = result.number;
            renderRows(result.content);
            const total = result.totalElements.toLocaleString("vi-VN");
            element("accountCount").textContent = `${total} tài khoản`;
            feedback.textContent = result.content.length ? "" : "Không tìm thấy tài khoản phù hợp.";
            element("accountPager").classList.remove("d-none");
            element("accountPage").textContent = `Trang ${page + 1} / ${Math.max(1, result.totalPages)}`;
            element("accountPrev").disabled = result.first;
            element("accountNext").disabled = result.last;
        } catch (error) {
            if (activeRequest !== requestId) return;
            feedback.className = "small mb-2 text-danger";
            feedback.textContent = error.message;
        }
    }

    function open(tab) {
        group = tab;
        element("accountBanner").classList.toggle("account-banner-staff", tab === "staff");
        element("accountHeading").textContent = labels[tab];
        element("accountFilters").reset();
        load();
    }

    async function deleteAccount(account) {
        if (saving || !ApiClient.getUser()?.isAdmin) return;
        if (!window.confirm(`Xóa tài khoản @${account.username}? Tài khoản sẽ mất quyền đăng nhập. Lịch sử đơn hàng vẫn được lưu.`)) return;
        const activeGroup = group;
        saving = true;
        try {
            await ApiClient.request(`/accounts/${activeGroup}/${account.id}`, { method: "DELETE" });
            ApiClient.showToast("Đã xóa tài khoản.");
            if (group === activeGroup) await load(page);
        } catch (error) {
            ApiClient.showToast(error.message, "danger");
        } finally {
            saving = false;
        }
    }

    function showEditor(account = null) {
        if (saving || !ApiClient.getUser()?.isAdmin) return;
        editing = account;
        const form = element("accountForm");
        form.reset();
        element("accountFormError").classList.add("d-none");
        element("accountModalTitle").textContent = account
            ? `Chỉnh sửa · ${account.fullName}` : `Thêm tài khoản · ${labels[group]}`;
        element("accountUsername").readOnly = Boolean(account);
        element("accountEnabledField").classList.toggle("d-none", !account);
        element("accountPassword").required = !account;
        element("accountConfirm").required = !account;
        element("accountPasswordHint").textContent = account
            ? "Để trống hai ô mật khẩu nếu muốn giữ mật khẩu hiện tại."
            : "Mật khẩu cần ít nhất 6 ký tự và tối đa 72 byte.";
        if (account) {
            for (const field of ["username", "fullName", "email", "phone", "enabled"]) {
                form.elements.namedItem(field).value = account[field] ?? "";
            }
        }
        bootstrap.Modal.getOrCreateInstance(element("accountModal")).show();
    }

    async function save(event) {
        event.preventDefault();
        if (saving) return;
        const form = event.currentTarget;
        const data = Object.fromEntries(new FormData(form));
        const errorNotice = element("accountFormError");
        errorNotice.classList.add("d-none");
        const activeGroup = group;
        const id = editing?.id;
        if (id) {
            delete data.username;
            data.enabled = data.enabled === "true";
        } else {
            delete data.enabled;
        }
        if (data.password !== data.confirmPassword) {
            errorNotice.textContent = "Mật khẩu xác nhận không khớp.";
            errorNotice.classList.remove("d-none");
            return;
        }

        saving = true;
        element("accountSave").disabled = true;
        try {
            await ApiClient.request(`/accounts/${activeGroup}${id ? "/" + id : ""}`, {
                method: id ? "PUT" : "POST",
                body: JSON.stringify(data)
            });
            bootstrap.Modal.getInstance(element("accountModal")).hide();
            ApiClient.showToast(id ? "Đã cập nhật tài khoản." : "Đã tạo tài khoản.");
            if (group === activeGroup) {
                if (!id) element("accountFilters").reset();
                await load(id ? page : 0);
            }
        } catch (error) {
            errorNotice.textContent = error.message;
            errorNotice.classList.remove("d-none");
        } finally {
            saving = false;
            element("accountSave").disabled = false;
        }
    }

    element("accountForm").addEventListener("submit", save);
    element("accountModal").addEventListener("hidden.bs.modal", () => element("accountForm").reset());
    element("accountFilters").addEventListener("submit", event => {
        event.preventDefault();
        load();
    });
    element("accountStatus").addEventListener("change", () => load());
    element("accountCreate").addEventListener("click", () => showEditor());
    element("accountPrev").addEventListener("click", () => load(page - 1));
    element("accountNext").addEventListener("click", () => load(page + 1));

    return { open };
})();
