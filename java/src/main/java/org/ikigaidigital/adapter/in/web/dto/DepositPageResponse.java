package org.ikigaidigital.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.ikigaidigital.application.model.TimeDepositPage;

import java.util.List;

public record DepositPageResponse(
        List<TimeDepositResponse> deposits,
        @Schema(description = "Pass as afterId to get the next page; null on the last page", nullable = true)
        Integer nextAfterId) {
    public static DepositPageResponse from(TimeDepositPage page) {
        return new DepositPageResponse(
                page.deposits().stream().map(TimeDepositResponse::from).toList(),
                page.nextAfterId());
    }
}
