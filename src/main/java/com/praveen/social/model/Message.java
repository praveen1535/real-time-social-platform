package com.praveen.social.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "messages")
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) private User sender;
    @ManyToOne(optional = false) private User receiver;
    @Column(nullable = false, length = 2000) private String content;
    private Instant createdAt = Instant.now();
    private boolean readFlag = false;

    public Message() {}
    public Message(User sender, User receiver, String content) {
        this.sender = sender; this.receiver = receiver; this.content = content;
    }
    public Long getId() { return id; }
    public User getSender() { return sender; }
    public User getReceiver() { return receiver; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isReadFlag() { return readFlag; }
    public void setReadFlag(boolean readFlag) { this.readFlag = readFlag; }
}
