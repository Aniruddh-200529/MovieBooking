package com.cinereserve.modules.orchestration;

import com.cinereserve.modules.payment.PaymentScenario;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(@NotNull PaymentScenario scenario) {}
