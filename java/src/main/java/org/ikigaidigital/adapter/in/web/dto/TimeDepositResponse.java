package org.ikigaidigital.adapter.in.web.dto;

import org.ikigaidigital.application.port.in.TimeDepositView;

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
    static TimeDepositResponse from(TimeDepositView deposit) {
        return new TimeDepositResponse(
                deposit.id(),
                deposit.planType(),
                deposit.balance(),
                deposit.openedDate(),
                deposit.lastInterestAppliedDate(),
                deposit.withdrawals().stream().map(WithdrawalResponse::from).toList());
    }
}
