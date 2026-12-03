package com.cinereserve.modules.notification;

public interface NotificationSender {
    DeliveryResult send(String recipient,String subject,String body);
    record DeliveryResult(boolean delivered,boolean simulated) {}
}
