package com.example.smartlibrary.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartlibrary.dto.AssignRoleRequest;
import com.example.smartlibrary.dto.UserResponse;
import com.example.smartlibrary.service.AuthService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<UserResponse> listUsers(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        return authService.listUsers(token);
    }

    @PatchMapping("/{id}/role")
    public UserResponse assignRole(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable String id,
            @RequestBody AssignRoleRequest request) {
        return authService.assignRole(token, id, request);
    }
}
