package com.wissen.product.account;

public enum Role {
    ADMIN("Admin"),
    RECRUITER("Recruiter"),
    DELIVERY_MANAGER("Delivery manager"),
    /** From the starter. Rows may hold it, but no call gives it. */
    MEMBER("Member");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    /** As people read it. */
    public String label() {
        return label;
    }
}
