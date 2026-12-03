package com.cinereserve.modules.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class NotificationSenderConfig {
    private static final Logger log=LoggerFactory.getLogger(NotificationSenderConfig.class);
    @Bean @ConditionalOnExpression("'${spring.mail.host:}' != ''")
    NotificationSender smtpNotificationSender(JavaMailSender mailSender,@Value("${spring.mail.from:no-reply@cinereserve.local}") String from){return (recipient,subject,body)->{SimpleMailMessage message=new SimpleMailMessage();message.setFrom(from);message.setTo(recipient);message.setSubject(subject);message.setText(body);mailSender.send(message);return new NotificationSender.DeliveryResult(true,false);};}
    @Bean @ConditionalOnMissingBean(NotificationSender.class)
    NotificationSender localNotificationSender(){return (recipient,subject,body)->{log.info("Demo notification for {}: {} — {}",recipient,subject,body);return new NotificationSender.DeliveryResult(false,true);};}
}
