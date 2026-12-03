package com.cinereserve.modules.show;

import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.booking.BookingService;
import com.cinereserve.modules.booking.BookingStatus;
import com.cinereserve.modules.payment.PaymentService;
import com.cinereserve.modules.payment.PaymentStatus;
import com.cinereserve.modules.ticket.TicketService;
import com.cinereserve.modules.orchestration.BookingWorkflowRepository;
import com.cinereserve.modules.orchestration.WorkflowStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShowCancellationProcessor {
    private final BookingService bookings;
    private final PaymentService payments;
    private final TicketService tickets;
    private final BookingWorkflowRepository workflows;

    public ShowCancellationProcessor(BookingService bookings, PaymentService payments, TicketService tickets,
            BookingWorkflowRepository workflows) {
        this.bookings = bookings;
        this.payments = payments;
        this.tickets = tickets;
        this.workflows = workflows;
    }

    @Transactional
    public BookingCancellationResult cancelBooking(Long showId, String reference, String email) {
        var booking = bookings.lockForShowCancellation(reference, showId);
        if (booking.status() != BookingStatus.PENDING_PAYMENT && booking.status() != BookingStatus.CONFIRMED) {
            return new BookingCancellationResult(email, reference, false, false);
        }

        var refund = payments.refundCapturedIfAny(reference, email);
        if (refund.isPresent() && refund.get().status() != PaymentStatus.SUCCEEDED) {
            throw new ConflictException("A captured payment could not be refunded yet.");
        }

        var cancelled = bookings.cancelForShow(reference, showId);
        if (cancelled.status() != BookingStatus.CANCELLED) {
            throw new ConflictException("The booking could not be cancelled yet.");
        }
        tickets.voidTickets(reference, email);
        workflows.findByBookingReferenceAndUserEmail(reference, email)
                .ifPresent(workflow -> workflow.transition(WorkflowStatus.CANCELLED));
        return new BookingCancellationResult(email, reference, true, refund.isPresent());
    }

    public record BookingCancellationResult(String email, String bookingReference,
            boolean cancelled, boolean refunded) {}
}
