package com.cinereserve.modules.notification;

import java.time.LocalDateTime;
import java.util.List;
import java.time.LocalDateTime;
import com.cinereserve.modules.booking.BookingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository notifications;private final NotificationSender sender;private final BookingService bookings;
    public NotificationService(NotificationRepository notifications,NotificationSender sender,BookingService bookings){this.notifications=notifications;this.sender=sender;this.bookings=bookings;}

    @Transactional public void bookingConfirmed(String email,String reference,String movie,String theatre,String showTime,String seats){bookings.lockForPayment(reference,email);String key="BOOKING_CONFIRMED:"+reference;if(!notifications.existsByEventKey(key))notifications.save(new Notification(email,key,"BOOKING_CONFIRMED","Your tickets are ready",movie+" at "+theatre+" · "+showTime+" · seats "+seats+" · booking "+reference));}
    @Transactional public void bookingCancelled(String email,String reference,String movie){bookings.lockForPayment(reference,email);String key="BOOKING_CANCELLED:"+reference;if(!notifications.existsByEventKey(key))notifications.save(new Notification(email,key,"BOOKING_CANCELLED","Booking cancelled",movie+" booking "+reference+" was cancelled. A refund update will follow if payment was captured."));}
    @Transactional public void showCancellationStarted(String email,String reference,String movie,LocalDateTime startsAt,String reason){bookings.lockForPayment(reference,email);String key="SHOW_CANCELLED:"+reference;if(!notifications.existsByEventKey(key))notifications.save(new Notification(email,key,"SHOW_CANCELLED","Show cancelled",movie+" on "+startsAt+" was cancelled. Reason: "+reason+". Any captured payment is being reviewed for refund."));}
    @Transactional public void showCancellationRefunded(String email,String reference){bookings.lockForPayment(reference,email);String key="SHOW_CANCELLED_REFUND:"+reference;if(!notifications.existsByEventKey(key))notifications.save(new Notification(email,key,"SHOW_CANCELLED","Refund processed","The refund for cancelled booking "+reference+" has been processed."));}
    @Transactional(readOnly=true) public List<NotificationView> inbox(String email){return notifications.findByUserEmailOrderByCreatedAtDesc(email).stream().map(NotificationView::from).toList();}
    @Transactional public void markRead(Long id,String email){Notification item=notifications.findById(id).filter(notification->notification.getUserEmail().equals(email)).orElseThrow(()->new IllegalArgumentException("Notification not found."));item.markRead();}

    @Scheduled(fixedDelayString="${app.notifications.scan-ms:10000}")
    @Transactional
    public void dispatch(){var pending=notifications.findTop50ByStatusAndNextAttemptAtLessThanOrderByCreatedAtAsc(NotificationStatus.PENDING,LocalDateTime.now());for(var item:pending)deliver(item.getId());}

    @Transactional
    public void deliver(Long id){Notification item=notifications.findById(id).orElse(null);if(item==null||item.getStatus()!=NotificationStatus.PENDING)return;try{var result=sender.send(item.getUserEmail(),item.getTitle(),item.getMessage());item.delivered(result.simulated());}catch(Exception failure){item.failed(failure.getMessage());}}
}
