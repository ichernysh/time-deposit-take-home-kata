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

    /**
     * Returns the next page of deposits matching {@code query}, ordered by opened date and id,
     * starting after {@code after}, or from the beginning when {@code after} is null.
     */
    List<TimeDeposit> loadInterestCandidates(InterestCandidateQuery query, DepositCursor after, int limit);

    void saveBalances(List<TimeDeposit> deposits);
}
