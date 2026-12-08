package org.ikigaidigital.application.port.out;

import org.ikigaidigital.application.model.TimeDepositView;

import java.util.List;

public interface LoadTimeDepositsPort {
    List<TimeDepositView> loadDepositsAfter(int afterId, int maxResults);
}
