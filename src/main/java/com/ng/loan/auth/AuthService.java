package com.ng.loan.auth;

import org.springframework.dao.DataIntegrityViolationException;
import com.ng.loan.user.Role;
import com.ng.loan.user.User;
import com.ng.loan.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public User register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyUsedException(request.email());
        }
        String hashed = passwordEncoder.encode(request.password());
        User user = new User(request.email(), hashed, Role.APPLICANT);
        try {
            // Two requests with the same new email can both pass existsByEmail.
            // The UNIQUE constraint stops the second insert; report it as 409, not 500.
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyUsedException(request.email());
        }
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        String token = tokenService.issue(user);
        return new LoginResponse(token, user.getRole());
    }
}
