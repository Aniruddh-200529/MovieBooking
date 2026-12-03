package com.cinereserve.modules.orchestration;

import com.cinereserve.modules.booking.BookingView;
import com.cinereserve.modules.payment.PaymentView;
import com.cinereserve.modules.ticket.TicketView;
import java.util.List;

public record CheckoutView(String workflowReference,WorkflowStatus workflowStatus,String message,
        BookingView booking,PaymentView payment,List<TicketView> tickets) {}
