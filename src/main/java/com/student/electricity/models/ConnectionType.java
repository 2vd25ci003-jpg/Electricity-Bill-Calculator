package com.student.electricity.models;

public enum ConnectionType {
    RESIDENTIAL("Residential"),
    COMMERCIAL("Commercial");

    private final String displayName;

    ConnectionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ConnectionType fromString(String value) {
        if (value == null) return RESIDENTIAL;
        for (ConnectionType type : values()) {
            if (type.name().equalsIgnoreCase(value.trim()) || type.displayName.equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        return RESIDENTIAL;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
