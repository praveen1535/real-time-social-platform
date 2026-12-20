package com.praveen.social.service;

import com.praveen.social.dto.Dtos.UserDto;
import com.praveen.social.model.User;
import com.praveen.social.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {
    private final UserRepository users;
    private final FollowRepository follows;
    public UserService(UserRepository users, FollowRepository follows) {
        this.users = users; this.follows = follows;
    }
    public User require(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + username));
    }
    public UserDto toDto(User u, User current) {
        boolean following = current != null && !current.getId().equals(u.getId())
                && follows.existsByFollowerAndFollowee(current, u);
        return new UserDto(u.getId(), u.getName(), u.getUsername(), u.getEmail(), u.getBio(),
                u.getCreatedAt(), follows.countByFollowee(u), follows.countByFollower(u), following);
    }
}
