package org.ikigaidigital.application.port.out;

import org.ikigaidigital.TimeDeposit;

import java.util.List;

public interface BalanceUpdatePort {
    /**
     * Serializes balance updates across application instances for the current transaction.
     *
     * @throws BalanceUpdateInProgressException if another update keeps the lock past the configured timeout
     */
    void lockBalanceUpdates();

    List<TimeDeposit> loadBatchAfter(int afterId, int limit);

    void saveBalances(List<TimeDeposit> deposits);
}
