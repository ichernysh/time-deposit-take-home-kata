package org.ikigaidigital.application.model;

import java.util.List;

public record TimeDepositPage(List<TimeDepositView> deposits, Integer nextAfterId) {
}
