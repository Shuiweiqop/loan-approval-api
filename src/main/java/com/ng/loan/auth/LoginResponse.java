package com.ng.loan.auth;

import com.ng.loan.user.Role;

public record LoginResponse(String token, Role role) {
}
