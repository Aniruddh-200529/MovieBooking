package com.cinereserve.modules.notification;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification,Long> {
    List<Notification> findByUserEmailOrderByCreatedAtDesc(String userEmail);
    boolean existsByEventKey(String eventKey);
    List<Notification> findTop50ByStatusAndNextAttemptAtLessThanOrderByCreatedAtAsc(NotificationStatus status,LocalDateTime cutoff);
}
