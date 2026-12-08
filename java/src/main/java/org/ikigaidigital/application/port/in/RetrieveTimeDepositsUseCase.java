package org.ikigaidigital.application.port.in;

import org.ikigaidigital.application.model.TimeDepositPage;

public interface RetrieveTimeDepositsUseCase {
    TimeDepositPage retrieveDeposits(int afterId, int limit);
}
