package org.ikigaidigital.application.port.in;

import java.util.List;

public record TimeDepositPage(List<TimeDepositView> deposits, Integer nextAfterId) {
}
