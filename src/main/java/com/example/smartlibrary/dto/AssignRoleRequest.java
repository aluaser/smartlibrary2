package com.example.smartlibrary.dto;

import com.example.smartlibrary.model.UserRole;

public class AssignRoleRequest {

    private UserRole role;

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }
}
