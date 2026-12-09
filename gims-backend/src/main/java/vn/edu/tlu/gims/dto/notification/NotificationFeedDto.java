package vn.edu.tlu.gims.dto.notification;

import java.util.List;

public class NotificationFeedDto {
    private long unreadCount;
    private List<NotificationDto> items;

    public NotificationFeedDto(long unreadCount, List<NotificationDto> items) {
        this.unreadCount = unreadCount;
        this.items = items;
    }

    public long getUnreadCount() { return unreadCount; }
    public void setUnreadCount(long unreadCount) { this.unreadCount = unreadCount; }

    public List<NotificationDto> getItems() { return items; }
    public void setItems(List<NotificationDto> items) { this.items = items; }
}
