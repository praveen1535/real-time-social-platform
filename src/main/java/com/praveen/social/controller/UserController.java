package com.praveen.social.controller;

import com.praveen.social.dto.Dtos.*;
import com.praveen.social.model.*;
import com.praveen.social.repository.*;
import com.praveen.social.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserRepository users;
    private final FollowRepository follows;
    private final UserService userService;
    private final NotificationService notifications;

    public UserController(UserRepository users, FollowRepository follows,
                          UserService userService, NotificationService notifications) {
        this.users = users; this.follows = follows;
        this.userService = userService; this.notifications = notifications;
    }

    @GetMapping("/search")
    public List<UserDto> search(@RequestParam(defaultValue = "") String q, Authentication auth) {
        User me = userService.require(auth.getName());
        List<User> found = q.isBlank() ? users.findAll()
                : users.findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(q, q);
        return found.stream()
                .filter(u -> !u.getId().equals(me.getId()))
                .map(u -> userService.toDto(u, me)).toList();
    }

    @GetMapping("/{username}")
    public UserDto profile(@PathVariable String username, Authentication auth) {
        return userService.toDto(userService.require(username), userService.require(auth.getName()));
    }

    @PutMapping("/me")
    public UserDto updateMe(@RequestBody UpdateProfileRequest req, Authentication auth) {
        User me = userService.require(auth.getName());
        if (req.name() != null && !req.name().isBlank()) me.setName(req.name());
        if (req.bio() != null) me.setBio(req.bio());
        return userService.toDto(users.save(me), me);
    }

    @PostMapping("/{username}/follow")
    public UserDto follow(@PathVariable String username, Authentication auth) {
        User me = userService.require(auth.getName());
        User target = userService.require(username);
        if (!me.getId().equals(target.getId()) && !follows.existsByFollowerAndFollowee(me, target)) {
            follows.save(new Follow(me, target));
            notifications.createAndPush(target, "FOLLOW",
                    me.getName() + " started following you", me.getUsername());
        }
        return userService.toDto(target, me);
    }

    @DeleteMapping("/{username}/follow")
    public UserDto unfollow(@PathVariable String username, Authentication auth) {
        User me = userService.require(auth.getName());
        User target = userService.require(username);
        follows.findByFollowerAndFollowee(me, target).ifPresent(follows::delete);
        return userService.toDto(target, me);
    }

    @GetMapping("/{username}/followers")
    public List<UserDto> followers(@PathVariable String username, Authentication auth) {
        User me = userService.require(auth.getName());
        return follows.findByFollowee(userService.require(username)).stream()
                .map(f -> userService.toDto(f.getFollower(), me)).toList();
    }

    @GetMapping("/{username}/following")
    public List<UserDto> following(@PathVariable String username, Authentication auth) {
        User me = userService.require(auth.getName());
        return follows.findByFollower(userService.require(username)).stream()
                .map(f -> userService.toDto(f.getFollowee(), me)).toList();
    }
}
