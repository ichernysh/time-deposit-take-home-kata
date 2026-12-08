package org.ikigaidigital.adapter.in.web.dto;

import org.ikigaidigital.application.port.in.WithdrawalView;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WithdrawalResponse(Integer id, BigDecimal amount, LocalDate date) {
    static WithdrawalResponse from(WithdrawalView withdrawal) {
        return new WithdrawalResponse(withdrawal.id(), withdrawal.amount(), withdrawal.date());
    }
}
