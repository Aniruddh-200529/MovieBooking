package com.cinereserve.modules.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentProviderConfig {
    @Bean @ConditionalOnMissingBean(PaymentProvider.class)
    PaymentProvider demoPaymentProvider(){return new DemoPaymentProvider();}
}
