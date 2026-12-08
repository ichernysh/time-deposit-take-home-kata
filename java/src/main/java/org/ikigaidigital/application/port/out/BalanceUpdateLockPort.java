package org.ikigaidigital.application.port.out;

public interface BalanceUpdateLockPort {
    /**
     * Serializes balance updates across application instances until the current transaction ends.
     *
     * @throws org.ikigaidigital.application.BalanceUpdateInProgressException if another update keeps
     *         the lock past the configured timeout
     */
    void acquire();
}
