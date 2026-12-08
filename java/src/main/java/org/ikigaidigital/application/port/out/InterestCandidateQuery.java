package org.ikigaidigital.application.port.out;

import java.time.LocalDate;

public record InterestCandidateQuery(LocalDate openedBefore, LocalDate lastAppliedBefore) {
}
