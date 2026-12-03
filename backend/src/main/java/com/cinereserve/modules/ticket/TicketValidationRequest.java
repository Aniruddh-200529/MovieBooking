package com.cinereserve.modules.ticket;

import jakarta.validation.constraints.NotBlank;

public record TicketValidationRequest(@NotBlank String verificationCode) {}
