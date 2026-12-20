package com.praveen.social.controller;

import com.praveen.social.dto.Dtos.*;
import com.praveen.social.model.User;
import com.praveen.social.repository.UserRepository;
import com.praveen.social.security.JwtService;
import com.praveen.social.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final UserService userService;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt, UserService userService) {
        this.users = users; this.encoder = encoder; this.jwt = jwt; this.userService = userService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        if (users.existsByUsername(req.username()) || users.existsByEmail(req.email()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email already taken");
        User u = users.save(new User(req.name(), req.username(), req.email(),
                encoder.encode(req.password()), ""));
        return new AuthResponse(jwt.generateToken(u.getUsername()), userService.toDto(u, u));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        // Accept email or username in the "email" field.
        User u = users.findByEmail(req.email())
                .or(() -> users.findByUsername(req.email()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!encoder.matches(req.password(), u.getPassword()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        return new AuthResponse(jwt.generateToken(u.getUsername()), userService.toDto(u, u));
    }

    @GetMapping("/me")
    public UserDto me(Authentication auth) {
        User u = userService.require(auth.getName());
        return userService.toDto(u, u);
    }
}
