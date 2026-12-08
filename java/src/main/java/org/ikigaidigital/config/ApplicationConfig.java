package org.ikigaidigital.config;

import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.TimeDepositService;
import org.ikigaidigital.application.port.out.BalanceUpdateLockPort;
import org.ikigaidigital.application.port.out.BalanceUpdatePort;
import org.ikigaidigital.application.port.out.LoadTimeDepositsPort;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(UpdateProperties.class)
public class ApplicationConfig {
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public TimeDepositService timeDepositService(LoadTimeDepositsPort loadTimeDepositsPort,
                                                 BalanceUpdatePort balanceUpdatePort,
                                                 BalanceUpdateLockPort balanceUpdateLock,
                                                 TimeDepositCalculator calculator,
                                                 Clock clock,
                                                 UpdateProperties updateProperties) {
        return new TimeDepositService(loadTimeDepositsPort, balanceUpdatePort, balanceUpdateLock, calculator, clock,
                updateProperties.batchSize());
    }
}
