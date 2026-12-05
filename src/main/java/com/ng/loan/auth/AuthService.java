package com.ng.loan.auth;

import com.ng.loan.user.Role;
import com.ng.loan.user.User;
import com.ng.loan.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyUsedException(request.email());
        }
        String hashed = passwordEncoder.encode(request.password());
        User user = new User(request.email(), hashed, Role.APPLICANT);
        return userRepository.save(user);
    }
}
