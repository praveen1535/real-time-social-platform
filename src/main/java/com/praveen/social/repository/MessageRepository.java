package com.praveen.social.repository;
import com.praveen.social.model.Message; import com.praveen.social.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findBySenderAndReceiverOrReceiverAndSenderOrderByCreatedAtAsc(User s1, User r1, User r2, User s2);
    List<Message> findBySenderOrReceiverOrderByCreatedAtDesc(User sender, User receiver);
    long countByReceiverAndSenderAndReadFlagFalse(User receiver, User sender);
}
