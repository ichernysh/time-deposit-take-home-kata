package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

public final class BasicInterestPolicy implements InterestPolicy {
    private static final double ANNUAL_RATE = 0.01;

    @Override
    public String planType() {
        return "basic";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit, long ageDays) {
        return ageDays > MINIMUM_ELIGIBLE_AGE_DAYS ? InterestPolicy.monthlyShare(deposit.getBalance(), ANNUAL_RATE) : 0;
    }
}
