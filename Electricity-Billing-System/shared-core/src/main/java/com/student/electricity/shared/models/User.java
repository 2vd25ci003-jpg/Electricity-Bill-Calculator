package com.student.electricity.shared.models;

public class User {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private Role role;
    private String linkedConsumerId;
    private boolean active = true;
    private long updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getLinkedConsumerId() { return linkedConsumerId; }
    public void setLinkedConsumerId(String linkedConsumerId) { this.linkedConsumerId = linkedConsumerId; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
