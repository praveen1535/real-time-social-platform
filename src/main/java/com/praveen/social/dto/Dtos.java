package com.praveen.social.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

/** All request/response DTOs as records. Entities (with passwords) are never returned directly. */
public class Dtos {
    public record RegisterRequest(@NotBlank String name, @NotBlank String username,
                                  @Email @NotBlank String email, @Size(min = 6) String password) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, UserDto user) {}
    public record UserDto(Long id, String name, String username, String email, String bio,
                          Instant createdAt, long followerCount, long followingCount, boolean following) {}
    public record UpdateProfileRequest(String name, String bio) {}
    public record MessageRequest(@NotBlank String receiverUsername, @NotBlank String content) {}
    public record MessageDto(Long id, String senderUsername, String receiverUsername,
                             String content, Instant createdAt, boolean readFlag) {}
    public record ConversationDto(String username, String name, String lastMessage,
                                  Instant lastMessageAt, long unreadCount) {}
    public record NotificationDto(Long id, String type, String text, String relatedUsername,
                                  Instant createdAt, boolean readFlag) {}
}
