package org.ikigaidigital.application.port.out;

import org.ikigaidigital.TimeDeposit;

import java.time.LocalDate;

public record DepositCursor(LocalDate openedDate, int id) {
    public static DepositCursor after(TimeDeposit deposit) {
        return new DepositCursor(deposit.getOpenedDate(), deposit.getId());
    }
}
