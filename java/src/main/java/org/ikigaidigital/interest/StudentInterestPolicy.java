package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

public final class StudentInterestPolicy implements InterestPolicy {
    private static final double ANNUAL_RATE = 0.03;
    private static final long STOPS_EARNING_AT_AGE_DAYS = 366;

    @Override
    public String planType() {
        return "student";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit, long ageDays) {
        return ageDays > INTEREST_FREE_PERIOD_DAYS && ageDays < STOPS_EARNING_AT_AGE_DAYS
                ? InterestPolicy.monthlyShare(deposit.getBalance(), ANNUAL_RATE)
                : 0;
    }
}
