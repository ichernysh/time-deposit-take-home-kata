package org.ikigaidigital.config;

import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.interest.BasicInterestPolicy;
import org.ikigaidigital.interest.InterestPolicy;
import org.ikigaidigital.interest.PremiumInterestPolicy;
import org.ikigaidigital.interest.StudentInterestPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DomainConfig {
    @Bean
    public InterestPolicy basicInterestPolicy() {
        return new BasicInterestPolicy();
    }

    @Bean
    public InterestPolicy studentInterestPolicy() {
        return new StudentInterestPolicy();
    }

    @Bean
    public InterestPolicy premiumInterestPolicy() {
        return new PremiumInterestPolicy();
    }

    @Bean
    public TimeDepositCalculator timeDepositCalculator(List<InterestPolicy> interestPolicies) {
        return new TimeDepositCalculator(interestPolicies);
    }
}
