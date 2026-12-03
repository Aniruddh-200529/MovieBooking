package com.cinereserve.modules.payment;

public interface PaymentProvider {
    ChargeResult charge(String paymentReference,long amountPaise,PaymentScenario scenario);
    boolean refund(String refundReference,String chargeReference,long amountPaise);
    String code();
    record ChargeResult(boolean successful,String failureReason) {}
}
