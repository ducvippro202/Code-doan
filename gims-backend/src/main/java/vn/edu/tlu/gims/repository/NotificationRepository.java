package vn.edu.tlu.gims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.tlu.gims.entity.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndReadFalse(Long userId);
}
