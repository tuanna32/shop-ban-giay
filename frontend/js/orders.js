/**
 * Quản lý Đơn hàng & Đồng bộ tồn kho Realtime — Phụ trách: Võ Văn Nam (PH72639)
 */
const OrdersModule = (() => {
    let currentPage = 0;
    let availableVariants = [];

    async function loadOrders(page = 0) {
        currentPage = page;
        const tbody = document.getElementById("ordersTableBody");
        tbody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">Đang tải danh sách đơn hàng...</td></tr>`;

        const params = new URLSearchParams({ page, size: 10 });
        const kw = document.getElementById("orderFilterKeyword")?.value?.trim();
        const st = document.getElementById("orderFilterStatus")?.value;
        if (kw) params.set("keyword", kw);
        if (st) params.set("status", st);

        try {
            const data = await ApiClient.request(`/orders?${params.toString()}`);
            const orders = data.content || [];
            const isAdmin = !!ApiClient.getUser()?.isAdmin;

            tbody.innerHTML = orders.length
                ? orders.map(o => `
                    <tr>
                        <td class="fw-bold text-primary">${App.escapeHtml(o.orderCode)}</td>
                        <td>
                            <div class="fw-semibold">${App.escapeHtml(o.customerName)}</div>
                            <small class="text-muted">${App.escapeHtml(o.customerPhone)}</small>
                        </td>
                        <td class="small text-muted">${App.escapeHtml(o.createdByName || "—")}</td>
                        <td class="text-center"><span class="badge bg-light text-dark border">${o.itemCount}</span></td>
                        <td class="text-end fw-bold text-danger">${App.formatVnd(o.totalAmount)}</td>
                        <td class="text-center">${App.statusBadge(o.status)}</td>
                        <td class="text-end">
                            <button class="btn btn-sm btn-outline-info me-1" title="Chi tiết / Đổi trạng thái" onclick="OrdersModule.openOrderDetail(${o.id})"><i class="bi bi-eye"></i></button>
                            ${isAdmin ? `<button class="btn btn-sm btn-outline-danger" title="Xóa mềm" onclick="OrdersModule.deleteOrder(${o.id}, '${App.escapeJs(o.orderCode)}')"><i class="bi bi-trash"></i></button>` : ""}
                        </td>
                    </tr>`).join("")
                : `<tr><td colspan="7" class="text-center py-4 text-muted">Không có đơn hàng nào</td></tr>`;

            document.getElementById("ordersPageInfo").textContent =
                `Trang ${(data.number || 0) + 1}/${Math.max(1, data.totalPages || 1)} · Tổng ${data.totalElements || 0} đơn hàng`;
            App.renderPagination("ordersPagination", data.number || 0, data.totalPages || 0, "OrdersModule.loadOrders");
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function applyFilter(event) {
        event.preventDefault();
        loadOrders(0);
    }

    function resetFilter() {
        document.getElementById("orderFilterKeyword").value = "";
        document.getElementById("orderFilterStatus").value = "";
        loadOrders(0);
    }

    async function openCreateOrderModal() {
        try {
            availableVariants = await ApiClient.request("/products/variants/available");
            if (!availableVariants.length) {
                return ApiClient.showToast("Hiện không có biến thể giày nào còn tồn kho để lập đơn!", "warning");
            }
            ["ordCustomerName", "ordCustomerPhone", "ordShippingAddress", "ordNote"].forEach(id => {
                document.getElementById(id).value = "";
            });
            document.getElementById("orderItemsContainer").innerHTML = "";
            addOrderItemRow();
            bootstrap.Modal.getOrCreateInstance(document.getElementById("createOrderModal")).show();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    function addOrderItemRow() {
        const container = document.getElementById("orderItemsContainer");
        const row = document.createElement("div");
        row.className = "row g-2 align-items-center order-item-row";
        const optionsHtml = availableVariants.map(v =>
            `<option value="${v.id}" data-price="${v.price}" data-stock="${v.stockQuantity}">
                ${App.escapeHtml(v.productName)} | Size ${App.escapeHtml(v.size)} - ${App.escapeHtml(v.color)} (Tồn: ${v.stockQuantity} · ${App.formatVnd(v.price)})
            </option>`
        ).join("");
        row.innerHTML = `
            <div class="col-md-7">
                <select class="form-select form-select-sm order-var-select" onchange="OrdersModule.recalcTotal()">${optionsHtml}</select>
            </div>
            <div class="col-5 col-md-2">
                <input type="number" class="form-control form-control-sm order-qty-input" value="1" min="1" oninput="OrdersModule.recalcTotal()">
            </div>
            <div class="col-5 col-md-2 text-end fw-semibold small text-danger order-line-subtotal">0 đ</div>
            <div class="col-2 col-md-1 text-end">
                <button type="button" class="btn btn-sm btn-outline-danger" onclick="this.closest('.order-item-row').remove(); OrdersModule.recalcTotal();">
                    <i class="bi bi-x-lg"></i>
                </button>
            </div>`;
        container.appendChild(row);
        recalcTotal();
    }

    function recalcTotal() {
        let total = 0;
        document.querySelectorAll(".order-item-row").forEach(row => {
            const sel = row.querySelector(".order-var-select");
            const opt = sel.options[sel.selectedIndex];
            const price = Number(opt?.dataset?.price || 0);
            const qty = Math.max(0, Number(row.querySelector(".order-qty-input").value || 0));
            const sub = price * qty;
            row.querySelector(".order-line-subtotal").textContent = App.formatVnd(sub);
            total += sub;
        });
        document.getElementById("orderRealtimeTotal").textContent = App.formatVnd(total);
    }

    async function saveOrder(event) {
        event.preventDefault();
        const items = [];
        document.querySelectorAll(".order-item-row").forEach(row => {
            const variantId = Number(row.querySelector(".order-var-select").value);
            const quantity = Number(row.querySelector(".order-qty-input").value);
            if (variantId && quantity > 0) items.push({ productVariantId: variantId, quantity });
        });
        if (!items.length) {
            return ApiClient.showToast("Vui lòng chọn ít nhất 1 sản phẩm!", "warning");
        }

        const payload = {
            customerName: document.getElementById("ordCustomerName").value.trim(),
            customerPhone: document.getElementById("ordCustomerPhone").value.trim(),
            shippingAddress: document.getElementById("ordShippingAddress").value.trim(),
            note: document.getElementById("ordNote").value.trim(),
            items
        };

        try {
            const res = await ApiClient.request("/orders", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            bootstrap.Modal.getInstance(document.getElementById("createOrderModal")).hide();
            ApiClient.showToast(res.message || "Tạo đơn hàng thành công & đã trừ tồn kho!");
            loadOrders(0);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function openOrderDetail(id) {
        try {
            const o = await ApiClient.request(`/orders/${id}`);
            document.getElementById("detailOrderId").value = o.id;
            document.getElementById("orderDetailTitle").textContent = `Chi tiết đơn hàng ${o.orderCode}`;
            document.getElementById("detOrdCustomer").textContent = o.customerName;
            document.getElementById("detOrdPhone").textContent = o.customerPhone;
            document.getElementById("detOrdAddress").textContent = o.shippingAddress;
            document.getElementById("detOrdCreator").textContent = o.createdByName || "—";
            document.getElementById("detOrdNote").textContent = o.note || "Không có ghi chú";
            document.getElementById("detOrdStatusBadge").innerHTML = App.statusBadge(o.status);
            document.getElementById("detOrdNewStatus").value = o.status;
            document.getElementById("detOrdTotal").textContent = App.formatVnd(o.totalAmount);

            const tbody = document.getElementById("detOrdItemsBody");
            tbody.innerHTML = (o.items || []).map(it => `
                <tr>
                    <td class="fw-semibold">${App.escapeHtml(it.productName)}</td>
                    <td>Size ${App.escapeHtml(it.size)} · ${App.escapeHtml(it.color)}</td>
                    <td class="text-center">${it.quantity}</td>
                    <td class="text-end">${App.formatVnd(it.unitPrice)}</td>
                    <td class="text-end fw-semibold">${App.formatVnd(it.subtotal)}</td>
                </tr>`).join("");

            bootstrap.Modal.getOrCreateInstance(document.getElementById("orderDetailModal")).show();
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function updateOrderStatus() {
        const id = document.getElementById("detailOrderId").value;
        const status = document.getElementById("detOrdNewStatus").value;
        try {
            const res = await ApiClient.request(`/orders/${id}/status`, {
                method: "PATCH",
                body: JSON.stringify({ status })
            });
            ApiClient.showToast(res.message || "Đã cập nhật trạng thái đơn hàng!");
            await openOrderDetail(Number(id));
            loadOrders(currentPage);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    async function deleteOrder(id, code) {
        if (!confirm(`Xác nhận xóa mềm đơn hàng ${code}?`)) return;
        try {
            const res = await ApiClient.request(`/orders/${id}`, { method: "DELETE" });
            ApiClient.showToast(res.message || "Đã xóa mềm đơn hàng!");
            loadOrders(currentPage);
        } catch (err) {
            ApiClient.showToast(err.message, "danger");
        }
    }

    return {
        loadOrders, applyFilter, resetFilter,
        openCreateOrderModal, addOrderItemRow, recalcTotal, saveOrder,
        openOrderDetail, updateOrderStatus, deleteOrder
    };
})();
