package vn.edu.tlu.gims.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.tlu.gims.dto.notification.NotificationDto;
import vn.edu.tlu.gims.dto.notification.NotificationFeedDto;
import vn.edu.tlu.gims.entity.Notification;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.entity.enums.NotificationType;
import vn.edu.tlu.gims.entity.enums.Role;
import vn.edu.tlu.gims.exception.ResourceNotFoundException;
import vn.edu.tlu.gims.repository.NotificationRepository;
import vn.edu.tlu.gims.repository.UserRepository;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public NotificationFeedDto getMyNotifications(Long userId) {
        List<NotificationDto> items = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationDto::fromEntity)
                .toList();
        long unreadCount = notificationRepository.countByUserIdAndReadFalse(userId);
        return new NotificationFeedDto(unreadCount, items);
    }

    @Transactional
    public NotificationDto markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo ID=" + notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền thao tác thông báo của người dùng khác");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return NotificationDto.fromEntity(notification);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        int updated = 0;
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
                updated++;
            }
        }
        if (updated > 0) {
            notificationRepository.saveAll(list);
        }
        return updated;
    }

    @Transactional
    public void notifyUser(User user, String title, String message, NotificationType type) {
        if (user == null) {
            return;
        }
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(truncate(title, 200));
        n.setMessage(message);
        n.setType(type != null ? type : NotificationType.SYSTEM);
        n.setRead(false);
        notificationRepository.save(n);
    }

    @Transactional
    public boolean notifyIfNotExists(User user, String title, String message, NotificationType type) {
        if (user == null) {
            return false;
        }
        String safeTitle = truncate(title, 200);
        NotificationType safeType = type != null ? type : NotificationType.SYSTEM;
        if (notificationRepository.existsByUserIdAndTitleAndType(user.getId(), safeTitle, safeType)) {
            return false;
        }
        notifyUser(user, safeTitle, message, safeType);
        return true;
    }

    @Transactional
    public void notifyAllLecturers(String title, String message, NotificationType type) {
        List<User> lecturers = userRepository.findByRoleInOrderByIdDesc(List.of(Role.GIANGVIEN));
        for (User gv : lecturers) {
            if (gv.isActive()) {
                notifyUser(gv, title, message, type);
            }
        }
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return "";
        return val.length() <= maxLen ? val : val.substring(0, maxLen - 3) + "...";
    }
}
