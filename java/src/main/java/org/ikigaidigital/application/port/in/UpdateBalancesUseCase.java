package org.ikigaidigital.application.port.in;

import java.time.LocalDate;

/**
 * Adds one month of interest to every deposit, as the calculator does on each call.
 * Both methods throw {@link org.ikigaidigital.application.BalanceUpdateInProgressException}
 * when another update keeps the update lock past the configured timeout.
 */
public interface UpdateBalancesUseCase {
    void updateAllBalances(LocalDate asOfDate);

    void updateAllBalancesAsOfToday();
}
