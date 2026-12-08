package org.ikigaidigital.adapter.in.web.dto;

import org.ikigaidigital.application.port.in.TimeDepositPage;

import java.util.List;

public record DepositPageResponse(List<TimeDepositResponse> deposits, Integer nextAfterId) {
    public static DepositPageResponse from(TimeDepositPage page) {
        return new DepositPageResponse(
                page.deposits().stream().map(TimeDepositResponse::from).toList(),
                page.nextAfterId());
    }
}
