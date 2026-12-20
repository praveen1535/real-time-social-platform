package com.praveen.social.controller;

import com.praveen.social.dto.Dtos.NotificationDto;
import com.praveen.social.model.User;
import com.praveen.social.repository.NotificationRepository;
import com.praveen.social.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class NotificationController {
    private final NotificationRepository repo;
    private final UserService userService;
    private final NotificationService service;

    public NotificationController(NotificationRepository repo, UserService userService, NotificationService service) {
        this.repo = repo; this.userService = userService; this.service = service;
    }

    @GetMapping("/notifications")
    public List<NotificationDto> list(Authentication auth) {
        User me = userService.require(auth.getName());
        return repo.findByUserOrderByCreatedAtDesc(me).stream().map(service::toDto).toList();
    }

    @PatchMapping("/notifications/read-all")
    public Map<String, String> readAll(Authentication auth) {
        User me = userService.require(auth.getName());
        repo.findByUserOrderByCreatedAtDesc(me).stream()
                .filter(n -> !n.isReadFlag())
                .forEach(n -> { n.setReadFlag(true); repo.save(n); });
        return Map.of("status", "ok");
    }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok"); }
}
