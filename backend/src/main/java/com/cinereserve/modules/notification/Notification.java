package com.cinereserve.modules.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity @Table(name="notifications",uniqueConstraints=@UniqueConstraint(name="uk_notification_event",columnNames="eventKey"))
public class Notification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=190) private String userEmail;
    @Column(nullable=false,length=100) private String eventKey;
    @Column(nullable=false,length=32) private String eventType;
    @Column(nullable=false,length=120) private String title;
    @Column(nullable=false,length=1000) private String message;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private NotificationStatus status=NotificationStatus.PENDING;
    @Column(nullable=false) private int attempts=0;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(nullable=false) private LocalDateTime nextAttemptAt=LocalDateTime.now();
    private LocalDateTime readAt;
    @Column(length=300) private String lastError;
    protected Notification() {}
    public Notification(String userEmail,String eventKey,String eventType,String title,String message){this.userEmail=userEmail;this.eventKey=eventKey;this.eventType=eventType;this.title=title;this.message=message;this.createdAt=LocalDateTime.now();this.nextAttemptAt=createdAt;}
    public Long getId(){return id;} public String getUserEmail(){return userEmail;} public String getEventKey(){return eventKey;} public String getEventType(){return eventType;} public String getTitle(){return title;} public String getMessage(){return message;} public NotificationStatus getStatus(){return status;} public int getAttempts(){return attempts;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getReadAt(){return readAt;} public String getLastError(){return lastError;}
    public boolean isUnread(){return readAt==null;}
    public void markRead(){if(readAt==null)readAt=LocalDateTime.now();}
    public void delivered(boolean simulated){attempts++;status=simulated?NotificationStatus.SIMULATED:NotificationStatus.SENT;lastError=null;}
    public void failed(String error){attempts++;lastError=error==null?"Delivery failed.":error.substring(0,Math.min(300,error.length()));if(attempts>=5)status=NotificationStatus.FAILED;else nextAttemptAt=LocalDateTime.now().plusSeconds(Math.min(300,15L<<attempts));}
}
