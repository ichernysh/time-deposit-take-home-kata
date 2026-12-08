package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

public interface InterestPolicy {
    long MINIMUM_ELIGIBLE_AGE_DAYS = 30;
    int MONTHS_PER_YEAR = 12;

    String planType();

    double monthlyInterest(TimeDeposit deposit, long ageDays);

    static double monthlyShare(double balance, double annualRate) {
        return balance * annualRate / MONTHS_PER_YEAR;
    }
}
