package org.ikigaidigital.api.dto;

import java.util.List;

public record DepositPageResponse(List<TimeDepositResponse> deposits, Integer nextAfterId) {
}
