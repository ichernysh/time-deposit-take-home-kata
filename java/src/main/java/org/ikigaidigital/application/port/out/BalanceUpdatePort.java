package org.ikigaidigital.application.port.out;

import org.ikigaidigital.TimeDeposit;

import java.util.List;

public interface BalanceUpdatePort {
    List<TimeDeposit> loadBatchAfter(int afterId, int limit);

    void saveBalances(List<TimeDeposit> deposits);
}
