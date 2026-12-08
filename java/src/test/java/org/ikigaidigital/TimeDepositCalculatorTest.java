package org.ikigaidigital;

import org.ikigaidigital.interest.InterestPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class TimeDepositCalculatorTest {
    private static final LocalDate AS_OF_DATE = LocalDate.of(2024, 2, 15);

    @ParameterizedTest
    @MethodSource("balanceScenarios")
    void updateBalance_preservesExistingResults(String planType, long ageInDays, double initialBalance,
                                                double expectedBalance, LocalDate expectedAppliedDate) {
        TimeDeposit deposit = new TimeDeposit(
                1, planType, initialBalance, AS_OF_DATE.minusDays(ageInDays));

        new TimeDepositCalculator().updateBalance(List.of(deposit), AS_OF_DATE);

        assertThat(deposit.getBalance()).isEqualTo(expectedBalance);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(expectedAppliedDate);
    }

    @Test
    void updateBalance_letsAnAdditionalPlanPolicyDecideEligibility() {
        InterestPolicy flatPolicy = new InterestPolicy() {
            @Override
            public String planType() {
                return "flat";
            }

            @Override
            public double monthlyInterest(TimeDeposit deposit, long ageDays) {
                return 2.50;
            }
        };
        TimeDeposit deposit = new TimeDeposit(1, "flat", 100.00, AS_OF_DATE.minusDays(10));

        new TimeDepositCalculator(List.of(flatPolicy)).updateBalance(List.of(deposit), AS_OF_DATE);

        assertThat(deposit.getBalance()).isEqualTo(102.50);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(AS_OF_DATE);
    }

    @Test
    void updateBalance_keepsAnExistingAppliedDateWhenNoInterestIsDue() {
        LocalDate previouslyApplied = LocalDate.of(2023, 12, 15);
        TimeDeposit deposit = new TimeDeposit(1, "student", 1000.00, AS_OF_DATE.minusDays(400), previouslyApplied);

        new TimeDepositCalculator().updateBalance(List.of(deposit), AS_OF_DATE);

        assertThat(deposit.getBalance()).isEqualTo(1000.00);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(previouslyApplied);
    }

    @Test
    void updateBalance_updatesEveryDepositInOneCall() {
        TimeDeposit basic = new TimeDeposit(1, "basic", 1000.00, AS_OF_DATE.minusDays(45));
        TimeDeposit student = new TimeDeposit(2, "student", 2000.00, AS_OF_DATE.minusDays(45));
        TimeDeposit premium = new TimeDeposit(3, "premium", 3000.00, AS_OF_DATE.minusDays(46));

        new TimeDepositCalculator().updateBalance(List.of(basic, student, premium), AS_OF_DATE);

        assertThat(basic.getBalance()).isEqualTo(1000.83);
        assertThat(student.getBalance()).isEqualTo(2005.00);
        assertThat(premium.getBalance()).isEqualTo(3012.50);
    }

    private static Stream<Arguments> balanceScenarios() {
        return Stream.of(
                Arguments.of("basic", 45L, 1234567.00, 1235595.81, AS_OF_DATE),
                Arguments.of("basic", 30L, 1000.00, 1000.00, null),
                Arguments.of("basic", 45L, 6.00, 6.01, AS_OF_DATE),
                Arguments.of("basic", 45L, 342.00, 342.28, AS_OF_DATE),
                Arguments.of("basic", 366L, 1000.00, 1000.83, AS_OF_DATE),
                Arguments.of("student", 31L, 1000.00, 1002.50, AS_OF_DATE),
                Arguments.of("student", 365L, 1000.00, 1002.50, AS_OF_DATE),
                Arguments.of("student", 366L, 1000.00, 1000.00, null),
                Arguments.of("premium", 45L, 1000.00, 1000.00, null),
                Arguments.of("premium", 46L, 1000.00, 1004.17, AS_OF_DATE),
                Arguments.of("unknown", 100L, 1000.00, 1000.00, null)
        );
    }
}
