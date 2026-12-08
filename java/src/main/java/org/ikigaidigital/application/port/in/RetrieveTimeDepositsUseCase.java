package org.ikigaidigital.application.port.in;

import org.ikigaidigital.application.model.TimeDepositPage;

public interface RetrieveTimeDepositsUseCase {
    TimeDepositPage retrieveFirstPage(int limit);

    TimeDepositPage retrieveDeposits(int afterId, int limit);
}
