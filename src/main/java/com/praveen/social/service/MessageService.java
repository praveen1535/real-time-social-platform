package com.praveen.social.service;

import com.praveen.social.dto.Dtos.MessageDto;
import com.praveen.social.model.*;
import com.praveen.social.repository.MessageRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Single place that sends a chat message, used by both the REST endpoint and
 * the WebSocket handler: persist first (so history is never lost), then push
 * live to the receiver's and sender's private queues, then notify receiver.
 */
@Service
public class MessageService {
    private final MessageRepository messages;
    private final UserService userService;
    private final NotificationService notifications;
    private final SimpMessagingTemplate messaging;

    public MessageService(MessageRepository messages, UserService userService,
                          NotificationService notifications, SimpMessagingTemplate messaging) {
        this.messages = messages; this.userService = userService;
        this.notifications = notifications; this.messaging = messaging;
    }

    public MessageDto send(String senderUsername, String receiverUsername, String content) {
        User sender = userService.require(senderUsername);
        User receiver = userService.require(receiverUsername);
        Message saved = messages.save(new Message(sender, receiver, content.trim()));
        MessageDto dto = toDto(saved);
        messaging.convertAndSendToUser(receiver.getUsername(), "/queue/messages", dto);
        messaging.convertAndSendToUser(sender.getUsername(), "/queue/messages", dto); // echo to sender's other tabs
        notifications.createAndPush(receiver, "MESSAGE",
                sender.getName() + " sent you a message", sender.getUsername());
        return dto;
    }

    public MessageDto toDto(Message m) {
        return new MessageDto(m.getId(), m.getSender().getUsername(), m.getReceiver().getUsername(),
                m.getContent(), m.getCreatedAt(), m.isReadFlag());
    }
}
