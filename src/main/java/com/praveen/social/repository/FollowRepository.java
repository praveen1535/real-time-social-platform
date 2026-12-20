package com.praveen.social.repository;
import com.praveen.social.model.Follow; import com.praveen.social.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List; import java.util.Optional;
public interface FollowRepository extends JpaRepository<Follow, Long> {
    boolean existsByFollowerAndFollowee(User follower, User followee);
    Optional<Follow> findByFollowerAndFollowee(User follower, User followee);
    long countByFollowee(User followee);
    long countByFollower(User follower);
    List<Follow> findByFollowee(User followee);
    List<Follow> findByFollower(User follower);
}
