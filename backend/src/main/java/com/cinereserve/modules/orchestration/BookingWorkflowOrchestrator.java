package com.cinereserve.modules.orchestration;

import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.booking.BookingService;
import com.cinereserve.modules.booking.BookingStatus;
import com.cinereserve.modules.movie.MovieRepository;
import com.cinereserve.modules.notification.NotificationService;
import com.cinereserve.modules.payment.PaymentScenario;
import com.cinereserve.modules.payment.PaymentService;
import com.cinereserve.modules.payment.PaymentStatus;
import com.cinereserve.modules.payment.PaymentView;
import com.cinereserve.modules.payment.PaymentType;
import com.cinereserve.modules.show.ShowRepository;
import com.cinereserve.modules.theatre.TheatreRepository;
import com.cinereserve.modules.ticket.TicketService;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingWorkflowOrchestrator {
    private final BookingWorkflowRepository workflows;private final BookingService bookings;private final PaymentService payments;private final TicketService tickets;private final NotificationService notifications;private final ShowRepository shows;private final MovieRepository movies;private final TheatreRepository theatres;
    public BookingWorkflowOrchestrator(BookingWorkflowRepository workflows,BookingService bookings,PaymentService payments,TicketService tickets,NotificationService notifications,ShowRepository shows,MovieRepository movies,TheatreRepository theatres){this.workflows=workflows;this.bookings=bookings;this.payments=payments;this.tickets=tickets;this.notifications=notifications;this.shows=shows;this.movies=movies;this.theatres=theatres;}

    public CheckoutView checkout(String reference,String email,PaymentScenario scenario){
        var initial=bookings.get(reference,email);
        if(!shows.findById(initial.showId()).filter(com.cinereserve.modules.show.MovieShow::isActive).isPresent())throw new ConflictException("This show is no longer available for checkout.");
        BookingWorkflow workflow=workflows.findByBookingReferenceAndUserEmail(reference,email).orElseGet(()->workflows.save(new BookingWorkflow(reference,email)));
        if(workflow.getStatus()==WorkflowStatus.COMPLETED)return result(workflow,"Booking confirmed.");
        if(workflow.getStatus()==WorkflowStatus.PAYMENT_FAILED||workflow.getStatus()==WorkflowStatus.COMPENSATED)throw new ConflictException("This checkout cannot be retried. Select available seats to start a new booking.");
        if(initial.status()!=BookingStatus.PENDING_PAYMENT&&workflow.getStatus()!=WorkflowStatus.PAYMENT_CAPTURED&&workflow.getStatus()!=WorkflowStatus.BOOKING_CONFIRMED&&workflow.getStatus()!=WorkflowStatus.TICKETS_ISSUED)throw new ConflictException("This booking is not waiting for checkout.");
        PaymentView capturedPayment=null;
        try {
            var payment=payments.pay(reference,email,"checkout-"+reference,scenario);capturedPayment=payment;
            if(payment.status()==PaymentStatus.FAILED){bookings.failPayment(reference);workflow.transition(WorkflowStatus.PAYMENT_FAILED);workflows.save(workflow);return new CheckoutView(workflow.getWorkflowReference(),workflow.getStatus(),payment.failureReason(),bookings.get(reference,email),payment,java.util.List.of());}
            workflow.transition(WorkflowStatus.PAYMENT_CAPTURED);workflows.save(workflow);
            var booking=bookings.confirm(reference);
            workflow.transition(WorkflowStatus.BOOKING_CONFIRMED);workflows.save(workflow);
            var issued=tickets.issue(reference,email);
            workflow.transition(WorkflowStatus.TICKETS_ISSUED);workflows.save(workflow);
            var show=shows.findById(booking.showId()).orElseThrow();var movie=movies.findById(show.getMovieId()).orElseThrow();var theatre=theatres.findById(show.getTheatreId()).orElseThrow();
            String seatList=booking.seats().stream().map(seat->seat.rowLabel()+seat.seatNumber()).collect(java.util.stream.Collectors.joining(", "));
            notifications.bookingConfirmed(email,reference,movie.getTitle(),theatre.getName(),show.getStartsAt().toString(),seatList);
            workflow.transition(WorkflowStatus.COMPLETED);workflows.save(workflow);
            return new CheckoutView(workflow.getWorkflowReference(),workflow.getStatus(),"Your booking is confirmed. Tickets are ready.",booking,payment,issued);
        } catch(RuntimeException failure) {
            boolean refunded=false;
            if(capturedPayment!=null&&capturedPayment.status()==PaymentStatus.SUCCEEDED){try{refunded=payments.refund(reference,email).status()==PaymentStatus.SUCCEEDED;}catch(RuntimeException compensationFailure){failure.addSuppressed(compensationFailure);}}
            try {var current=bookings.get(reference,email);if(current.status()==BookingStatus.CONFIRMED){if(refunded){bookings.cancelConfirmed(reference,email);tickets.voidTickets(reference,email);}else{workflow.fail("Payment succeeded but the workflow needs recovery. "+failure.getMessage(),WorkflowStatus.BOOKING_CONFIRMED);workflows.save(workflow);throw new ConflictException("Payment was captured. Your booking is confirmed; ticket recovery is required.");}}else bookings.failPayment(reference);} catch(ConflictException recovery){throw recovery;} catch(RuntimeException releaseFailure){failure.addSuppressed(releaseFailure);}
            workflow.fail("Checkout failed. Compensation status: "+(refunded?"refunded":"no captured payment")+". "+failure.getMessage(),WorkflowStatus.COMPENSATED);workflows.save(workflow);
            throw new ConflictException(refunded?"Checkout could not finish. The payment was refunded and the seats were released.":"Checkout could not finish. The seat hold was released.");
        }
    }

    public CheckoutView cancel(String reference,String email){
        var booking=bookings.get(reference,email);if(booking.status()==BookingStatus.CANCELLED){var workflow=workflows.findByBookingReferenceAndUserEmail(reference,email).orElse(new BookingWorkflow(reference,email));return result(workflow,"Booking is already cancelled.");}
        if(booking.status()!=BookingStatus.CONFIRMED)throw new ConflictException("Only confirmed bookings can be cancelled here.");
        var show=shows.findById(booking.showId()).orElseThrow();if(show.getStartsAt().isBefore(LocalDateTime.now().plusHours(4)))throw new ConflictException("Bookings can be cancelled up to 4 hours before showtime.");
        BookingWorkflow workflow=workflows.findByBookingReferenceAndUserEmail(reference,email).orElseGet(()->workflows.save(new BookingWorkflow(reference,email)));
        workflow.transition(WorkflowStatus.CANCELLATION_PENDING);workflows.save(workflow);
        var refund=payments.refund(reference,email);
        if(refund.status()!=PaymentStatus.SUCCEEDED)throw new ConflictException("The refund could not be completed. The booking remains active.");
        var cancelled=bookings.cancelConfirmed(reference,email);
        tickets.voidTickets(reference,email);
        var movie=movies.findById(show.getMovieId()).orElseThrow();notifications.bookingCancelled(email,reference,movie.getTitle());
        workflow.transition(WorkflowStatus.CANCELLED);workflows.save(workflow);
        return new CheckoutView(workflow.getWorkflowReference(),workflow.getStatus(),"Booking cancelled and payment refunded.",cancelled,refund,java.util.List.of());
    }

    private CheckoutView result(BookingWorkflow workflow,String message){var booking=bookings.get(workflow.getBookingReference(),workflow.getUserEmail());var paymentsForBooking=payments.history(workflow.getBookingReference(),workflow.getUserEmail());var payment=paymentsForBooking.isEmpty()?null:paymentsForBooking.getFirst();var issued=booking.status()==BookingStatus.CONFIRMED?tickets.get(workflow.getBookingReference(),workflow.getUserEmail()):java.util.List.<com.cinereserve.modules.ticket.TicketView>of();return new CheckoutView(workflow.getWorkflowReference(),workflow.getStatus(),message,booking,payment,issued);}
}
