package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

public final class PremiumInterestPolicy implements InterestPolicy {
    private static final double ANNUAL_RATE = 0.05;
    private static final long EARNS_AFTER_AGE_DAYS = 45;

    @Override
    public String planType() {
        return "premium";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit, long ageDays) {
        return ageDays > EARNS_AFTER_AGE_DAYS ? InterestPolicy.monthlyShare(deposit.getBalance(), ANNUAL_RATE) : 0;
    }
}
