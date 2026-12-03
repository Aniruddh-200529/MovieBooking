package com.cinereserve.modules.payment;

import jakarta.validation.constraints.NotNull;

public record PaymentRequest(@NotNull PaymentScenario scenario) {}
