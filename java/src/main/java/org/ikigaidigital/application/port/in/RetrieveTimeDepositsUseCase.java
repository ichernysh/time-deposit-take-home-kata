package org.ikigaidigital.application.port.in;

public interface RetrieveTimeDepositsUseCase {
    TimeDepositPage retrieveDeposits(int afterId, int limit);
}
