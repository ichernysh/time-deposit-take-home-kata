package org.ikigaidigital.application.port.in;

import java.time.LocalDate;

public interface UpdateBalancesUseCase {
    void updateAllBalances(LocalDate asOfDate);
}
