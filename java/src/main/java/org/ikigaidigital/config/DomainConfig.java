package org.ikigaidigital.config;

import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.interest.InterestPolicies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainConfig {
    @Bean
    public TimeDepositCalculator timeDepositCalculator() {
        return new TimeDepositCalculator(InterestPolicies.defaults());
    }
}
