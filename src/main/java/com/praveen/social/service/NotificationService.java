package com.praveen.social.service;

import com.praveen.social.dto.Dtos.NotificationDto;
import com.praveen.social.model.*;
import com.praveen.social.repository.NotificationRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final SimpMessagingTemplate messaging;
    public NotificationService(NotificationRepository repo, SimpMessagingTemplate messaging) {
        this.repo = repo; this.messaging = messaging;
    }
    /** Save the notification, then push it live to that user's private queue (if online). */
    public NotificationDto createAndPush(User user, String type, String text, String relatedUsername) {
        Notification n = repo.save(new Notification(user, type, text, relatedUsername));
        NotificationDto dto = toDto(n);
        messaging.convertAndSendToUser(user.getUsername(), "/queue/notifications", dto);
        return dto;
    }
    public NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getText(),
                n.getRelatedUsername(), n.getCreatedAt(), n.isReadFlag());
    }
}
