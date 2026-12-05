package com.ng.loan.auth;

import com.ng.loan.user.Role;
import com.ng.loan.user.User;

public record UserResponse(Long id, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
