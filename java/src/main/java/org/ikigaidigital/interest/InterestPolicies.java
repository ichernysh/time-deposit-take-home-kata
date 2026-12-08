package org.ikigaidigital.interest;

import java.util.List;

public final class InterestPolicies {
    private InterestPolicies() {
    }

    public static List<InterestPolicy> defaults() {
        return List.of(new BasicInterestPolicy(), new StudentInterestPolicy(), new PremiumInterestPolicy());
    }
}
