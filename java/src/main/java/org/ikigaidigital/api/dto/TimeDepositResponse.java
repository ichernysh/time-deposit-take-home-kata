package org.ikigaidigital.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TimeDepositResponse(
        Integer id,
        String planType,
        BigDecimal balance,
        LocalDate openedDate,
        LocalDate lastInterestAppliedDate,
        List<WithdrawalResponse> withdrawals) {
}
