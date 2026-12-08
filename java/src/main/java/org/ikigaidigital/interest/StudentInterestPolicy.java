package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

public final class StudentInterestPolicy implements InterestPolicy {
    private static final double ANNUAL_RATE = 0.03;
    private static final long MAXIMUM_AGE_DAYS = 366;

    @Override
    public String planType() {
        return "student";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit, long ageDays) {
        return ageDays > MINIMUM_ELIGIBLE_AGE_DAYS && ageDays < MAXIMUM_AGE_DAYS
                ? InterestPolicy.monthlyShare(deposit.getBalance(), ANNUAL_RATE)
                : 0;
    }
}
