package org.ikigaidigital;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class TimeDepositCalculator {
    public static final long MINIMUM_ELIGIBLE_AGE_DAYS = 30;
    private static final long PREMIUM_MINIMUM_AGE_DAYS = 45;
    private static final long STUDENT_MAXIMUM_AGE_DAYS = 366;
    private static final int MONTHS_PER_YEAR = 12;
    private static final double BASIC_ANNUAL_RATE = 0.01;
    private static final double STUDENT_ANNUAL_RATE = 0.03;
    private static final double PREMIUM_ANNUAL_RATE = 0.05;
    private static final String BASIC_PLAN = "basic";
    private static final String STUDENT_PLAN = "student";
    private static final String PREMIUM_PLAN = "premium";

    public void updateBalance(List<TimeDeposit> deposits, LocalDate asOfDate) {
        for (TimeDeposit deposit : deposits) {
            long age = ChronoUnit.DAYS.between(deposit.getOpenedDate(), asOfDate);
            double interest = calculateInterest(deposit, age);
            double updatedBalance = deposit.getBalance()
                    + BigDecimal.valueOf(interest).setScale(2, RoundingMode.HALF_UP).doubleValue();
            deposit.setBalance(updatedBalance);
            if (interest > 0) {
                deposit.setLastInterestAppliedDate(asOfDate);
            }
        }
    }

    private static double calculateInterest(TimeDeposit deposit, long age) {
        if (age <= MINIMUM_ELIGIBLE_AGE_DAYS) {
            return 0;
        }

        return switch (deposit.getPlanType()) {
            case STUDENT_PLAN -> age < STUDENT_MAXIMUM_AGE_DAYS
                    ? deposit.getBalance() * STUDENT_ANNUAL_RATE / MONTHS_PER_YEAR
                    : 0;
            case PREMIUM_PLAN -> age > PREMIUM_MINIMUM_AGE_DAYS
                    ? deposit.getBalance() * PREMIUM_ANNUAL_RATE / MONTHS_PER_YEAR
                    : 0;
            case BASIC_PLAN -> deposit.getBalance() * BASIC_ANNUAL_RATE / MONTHS_PER_YEAR;
            default -> 0;
        };
    }
}
