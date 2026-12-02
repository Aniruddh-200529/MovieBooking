package com.cinereserve.modules.notification;

import java.time.LocalDateTime;

public record NotificationView(Long id,String eventType,String title,String message,NotificationStatus deliveryStatus,
        boolean unread,LocalDateTime createdAt) {
    static NotificationView from(Notification notification){return new NotificationView(notification.getId(),notification.getEventType(),notification.getTitle(),notification.getMessage(),notification.getStatus(),notification.isUnread(),notification.getCreatedAt());}
}
