package com.praveen.social.controller;

import com.praveen.social.dto.Dtos.MessageRequest;
import com.praveen.social.service.MessageService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/** Client sends STOMP messages to /app/chat.send; Principal is the JWT user set on CONNECT. */
@Controller
public class ChatWebSocketController {
    private final MessageService messageService;
    public ChatWebSocketController(MessageService messageService) { this.messageService = messageService; }

    @MessageMapping("/chat.send")
    public void send(MessageRequest req, Principal principal) {
        messageService.send(principal.getName(), req.receiverUsername(), req.content());
    }
}
