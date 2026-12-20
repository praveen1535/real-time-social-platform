package com.praveen.social.config;

import com.praveen.social.model.*;
import com.praveen.social.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Seeds demo users only when the database is empty, so the app is demoable instantly. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final FollowRepository follows;
    private final MessageRepository messages;
    private final NotificationRepository notifications;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, FollowRepository follows, MessageRepository messages,
                      NotificationRepository notifications, PasswordEncoder encoder) {
        this.users = users; this.follows = follows; this.messages = messages;
        this.notifications = notifications; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        String pw = encoder.encode("Demo@123");
        User praveen = users.save(new User("Praveen Bandi", "praveen", "praveen@demo.com", pw, "Java Full Stack Developer"));
        User priya = users.save(new User("Priya Sharma", "priya", "priya@demo.com", pw, "Frontend developer who loves React"));
        User rahul = users.save(new User("Rahul Verma", "rahul", "rahul@demo.com", pw, "Backend developer, Spring Boot fan"));
        User ananya = users.save(new User("Ananya Rao", "ananya", "ananya@demo.com", pw, "Product designer and coffee lover"));

        follows.save(new Follow(praveen, priya));
        follows.save(new Follow(priya, praveen));
        follows.save(new Follow(praveen, rahul));
        follows.save(new Follow(rahul, praveen));
        follows.save(new Follow(ananya, praveen));

        messages.save(new Message(priya, praveen, "Hi Praveen! Welcome to the platform 👋"));
        messages.save(new Message(praveen, priya, "Thanks Priya! This chat is real-time over WebSockets."));
        messages.save(new Message(priya, praveen, "Nice — try opening two browser windows and messaging yourself."));
        notifications.save(new Notification(praveen, "FOLLOW", "Priya Sharma started following you", "priya"));
    }
}
