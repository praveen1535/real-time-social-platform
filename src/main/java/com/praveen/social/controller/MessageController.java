package com.praveen.social.controller;

import com.praveen.social.dto.Dtos.*;
import com.praveen.social.model.*;
import com.praveen.social.repository.MessageRepository;
import com.praveen.social.service.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class MessageController {
    private final MessageRepository messages;
    private final UserService userService;
    private final MessageService messageService;

    public MessageController(MessageRepository messages, UserService userService, MessageService messageService) {
        this.messages = messages; this.userService = userService; this.messageService = messageService;
    }

    @PostMapping("/messages")
    public MessageDto send(@Valid @RequestBody MessageRequest req, Authentication auth) {
        return messageService.send(auth.getName(), req.receiverUsername(), req.content());
    }

    @GetMapping("/messages/{username}")
    public List<MessageDto> history(@PathVariable String username, Authentication auth) {
        User me = userService.require(auth.getName());
        User other = userService.require(username);
        List<Message> list = messages
                .findBySenderAndReceiverOrReceiverAndSenderOrderByCreatedAtAsc(me, other, me, other);
        // Opening the chat marks messages they sent me as read.
        list.stream().filter(m -> m.getReceiver().getId().equals(me.getId()) && !m.isReadFlag())
                .forEach(m -> { m.setReadFlag(true); messages.save(m); });
        return list.stream().map(messageService::toDto).toList();
    }

    @GetMapping("/conversations")
    public List<ConversationDto> conversations(Authentication auth) {
        User me = userService.require(auth.getName());
        Map<String, ConversationDto> byUser = new LinkedHashMap<>();
        for (Message m : messages.findBySenderOrReceiverOrderByCreatedAtDesc(me, me)) {
            User other = m.getSender().getId().equals(me.getId()) ? m.getReceiver() : m.getSender();
            byUser.computeIfAbsent(other.getUsername(), k -> new ConversationDto(
                    other.getUsername(), other.getName(), m.getContent(), m.getCreatedAt(),
                    messages.countByReceiverAndSenderAndReadFlagFalse(me, other)));
        }
        return new ArrayList<>(byUser.values());
    }
}
