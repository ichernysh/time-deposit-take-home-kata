package org.ikigaidigital;

import org.ikigaidigital.interest.BasicInterestPolicy;
import org.ikigaidigital.interest.InterestPolicy;
import org.ikigaidigital.interest.PremiumInterestPolicy;
import org.ikigaidigital.interest.StudentInterestPolicy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class TimeDepositCalculator {
    public static final long MINIMUM_ELIGIBLE_AGE_DAYS = 30;

    private final Map<String, InterestPolicy> policiesByPlanType;

    public TimeDepositCalculator() {
        this(List.of(new BasicInterestPolicy(), new StudentInterestPolicy(), new PremiumInterestPolicy()));
    }

    public TimeDepositCalculator(List<InterestPolicy> policies) {
        this.policiesByPlanType = policies.stream()
                .collect(Collectors.toUnmodifiableMap(InterestPolicy::planType, Function.identity()));
    }

    public void updateBalance(List<TimeDeposit> deposits, LocalDate asOfDate) {
        for (TimeDeposit deposit : deposits) {
            long ageDays = ChronoUnit.DAYS.between(deposit.getOpenedDate(), asOfDate);
            double interest = calculateInterest(deposit, ageDays);
            double updatedBalance = deposit.getBalance()
                    + new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP).doubleValue();
            deposit.setBalance(updatedBalance);
            if (interest > 0) {
                deposit.setLastInterestAppliedDate(asOfDate);
            }
        }
    }

    private double calculateInterest(TimeDeposit deposit, long ageDays) {
        if (ageDays <= MINIMUM_ELIGIBLE_AGE_DAYS) {
            return 0;
        }

        InterestPolicy policy = policiesByPlanType.get(deposit.getPlanType());
        return policy == null ? 0 : policy.monthlyInterest(deposit, ageDays);
    }
}
