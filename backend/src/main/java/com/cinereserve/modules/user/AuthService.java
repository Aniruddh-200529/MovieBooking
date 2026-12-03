package com.cinereserve.modules.user;

import com.cinereserve.config.JwtService;
import com.cinereserve.modules.user.AuthDtos.AuthResponse;
import com.cinereserve.modules.user.AuthDtos.LoginRequest;
import com.cinereserve.modules.user.AuthDtos.RegisterRequest;
import com.cinereserve.modules.user.AuthDtos.UserView;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authenticationManager;
    private final JwtService tokens;

    public AuthService(UserRepository users, PasswordEncoder passwords, AuthenticationManager authenticationManager, JwtService tokens) {
        this.users = users;
        this.passwords = passwords;
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new IllegalArgumentException("An account with this email already exists.");
        UserAccount user;
        try {
            user = users.saveAndFlush(new UserAccount(request.fullName().trim(), email, passwords.encode(request.password())));
        } catch (DataIntegrityViolationException race) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        return response(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        return response(users.findByEmail(email).orElseThrow());
    }

    public UserView currentUser(String email) {
        return UserView.from(users.findByEmail(email).orElseThrow());
    }

    private AuthResponse response(UserAccount user) {
        return new AuthResponse(tokens.create(user), "Bearer", UserView.from(user));
    }
}
