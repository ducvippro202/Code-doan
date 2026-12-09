package vn.edu.tlu.gims.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.tlu.gims.dto.common.ApiResponse;
import vn.edu.tlu.gims.dto.notification.NotificationDto;
import vn.edu.tlu.gims.dto.notification.NotificationFeedDto;
import vn.edu.tlu.gims.security.GimsUserDetails;
import vn.edu.tlu.gims.service.NotificationService;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/my")
    public ApiResponse<NotificationFeedDto> getMyNotifications(@AuthenticationPrincipal GimsUserDetails principal) {
        return ApiResponse.ok(notificationService.getMyNotifications(principal.getId()));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<NotificationDto> markRead(
            @AuthenticationPrincipal GimsUserDetails principal,
            @PathVariable Long id
    ) {
        return ApiResponse.ok("Đã đánh dấu đã đọc", notificationService.markAsRead(principal.getId(), id));
    }

    @PatchMapping("/read-all")
    public ApiResponse<Map<String, Integer>> markAllRead(@AuthenticationPrincipal GimsUserDetails principal) {
        int updated = notificationService.markAllAsRead(principal.getId());
        return ApiResponse.ok("Đã đánh dấu tất cả thông báo là đã đọc", Map.of("updatedCount", updated));
    }
}
