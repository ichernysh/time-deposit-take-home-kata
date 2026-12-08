package org.ikigaidigital.application.port.out;

public class BalanceUpdateInProgressException extends RuntimeException {
    public BalanceUpdateInProgressException(Throwable cause) {
        super("Another balance update still holds the lock", cause);
    }
}
