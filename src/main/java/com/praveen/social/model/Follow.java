package com.praveen.social.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "follows", uniqueConstraints = @UniqueConstraint(columnNames = {"follower_id", "followee_id"}))
public class Follow {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) private User follower;
    @ManyToOne(optional = false) private User followee;
    private Instant createdAt = Instant.now();

    public Follow() {}
    public Follow(User follower, User followee) { this.follower = follower; this.followee = followee; }
    public Long getId() { return id; }
    public User getFollower() { return follower; }
    public User getFollowee() { return followee; }
    public Instant getCreatedAt() { return createdAt; }
}
