package com.cinereserve.modules.payment;

import org.springframework.stereotype.Component;

@Component
public class DemoPaymentProvider implements PaymentProvider {
    @Override public ChargeResult charge(String paymentReference,long amountPaise,PaymentScenario scenario){
        if(amountPaise<=0)return new ChargeResult(false,"Invalid payment amount.");
        return scenario==PaymentScenario.SUCCESS?new ChargeResult(true,null):new ChargeResult(false,"Demo payment was declined by the test scenario.");
    }
    @Override public boolean refund(String refundReference,String chargeReference,long amountPaise){return amountPaise>0;}
    @Override public String code(){return "DEMO";}
}
