package com.connor.stockreportgenerator.config;

import org.apache.activemq.RedeliveryPolicy;
import org.apache.activemq.command.ActiveMQQueue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.activemq.autoconfigure.ActiveMQAutoConfiguration;
import org.springframework.boot.activemq.autoconfigure.ActiveMQConnectionFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.support.converter.JacksonJsonMessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;

@Configuration
public class JmsConfiguration {

    @Bean
    MessageConverter jmsMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName("_type");
        return converter;
    }

    @Bean
    ActiveMQConnectionFactoryCustomizer redeliveryPolicyCustomizer(
            @Value("${app.queue.value-metric-report}") String queue,
            @Value("${app.jms.max-redeliveries}") int maxRedeliveries) {
        return factory -> {
            RedeliveryPolicy policy = new RedeliveryPolicy();
            policy.setMaximumRedeliveries(maxRedeliveries);
            policy.setInitialRedeliveryDelay(5_000);
            policy.setUseExponentialBackOff(true);
            policy.setBackOffMultiplier(2.0);
            policy.setMaximumRedeliveryDelay(60_000);

            factory.getRedeliveryPolicyMap().put(new ActiveMQQueue(queue), policy);
        };
    }
}

