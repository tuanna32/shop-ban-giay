package com.shoestore.enums;

public enum OrderStatus {
    PENDING("Chờ xác nhận", "warning"),
    CONFIRMED("Đã xác nhận", "info"),
    SHIPPING("Đang giao hàng", "primary"),
    COMPLETED("Hoàn thành", "success"),
    CANCELLED("Đã hủy", "danger");

    private final String displayName;
    private final String badgeClass;

    OrderStatus(String displayName, String badgeClass) {
        this.displayName = displayName;
        this.badgeClass = badgeClass;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
