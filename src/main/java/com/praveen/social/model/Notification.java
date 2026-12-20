package com.praveen.social.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) private User user; // who receives it
    private String type; // FOLLOW or MESSAGE
    private String text;
    private String relatedUsername;
    private Instant createdAt = Instant.now();
    private boolean readFlag = false;

    public Notification() {}
    public Notification(User user, String type, String text, String relatedUsername) {
        this.user = user; this.type = type; this.text = text; this.relatedUsername = relatedUsername;
    }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getType() { return type; }
    public String getText() { return text; }
    public String getRelatedUsername() { return relatedUsername; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isReadFlag() { return readFlag; }
    public void setReadFlag(boolean readFlag) { this.readFlag = readFlag; }
}
