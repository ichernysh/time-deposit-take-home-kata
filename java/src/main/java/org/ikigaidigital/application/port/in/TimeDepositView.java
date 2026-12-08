package org.ikigaidigital.application.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TimeDepositView(
        int id,
        String planType,
        BigDecimal balance,
        LocalDate openedDate,
        LocalDate lastInterestAppliedDate,
        List<WithdrawalView> withdrawals) {
}
