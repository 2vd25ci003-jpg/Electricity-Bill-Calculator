package com.student.electricity.shared.models;

public enum Role {
    ADMIN, STAFF, CUSTOMER;

    public static Role fromString(String value) {
        if (value == null) return CUSTOMER;
        for (Role r : values()) {
            if (r.name().equalsIgnoreCase(value.trim())) return r;
        }
        return CUSTOMER;
    }
}
