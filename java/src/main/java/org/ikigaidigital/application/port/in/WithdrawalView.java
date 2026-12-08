package org.ikigaidigital.application.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WithdrawalView(int id, BigDecimal amount, LocalDate date) {
}
