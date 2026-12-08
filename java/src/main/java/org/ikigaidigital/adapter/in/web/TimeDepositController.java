package org.ikigaidigital.adapter.in.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.ikigaidigital.adapter.in.web.dto.DepositPageResponse;
import org.ikigaidigital.application.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.UpdateBalancesUseCase;
import org.ikigaidigital.application.port.out.BalanceUpdateInProgressException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/time-deposits")
public class TimeDepositController {
    private static final String DEFAULT_PAGE_SIZE = "100";
    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 500;
    private static final String DEFAULT_AFTER_ID = "0";

    private final RetrieveTimeDepositsUseCase retrieveTimeDeposits;
    private final UpdateBalancesUseCase updateBalances;

    public TimeDepositController(RetrieveTimeDepositsUseCase retrieveTimeDeposits,
                                 UpdateBalancesUseCase updateBalances) {
        this.retrieveTimeDeposits = retrieveTimeDeposits;
        this.updateBalances = updateBalances;
    }

    @GetMapping
    public DepositPageResponse retrieveDeposits(
            @RequestParam(defaultValue = DEFAULT_AFTER_ID) int afterId,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) @Min(MIN_PAGE_SIZE) @Max(MAX_PAGE_SIZE) int limit) {
        return DepositPageResponse.from(retrieveTimeDeposits.retrieveDeposits(afterId, limit));
    }

    @PostMapping("/update-balances")
    public ResponseEntity<Void> updateBalances(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate) {
        LocalDate today = LocalDate.now();
        LocalDate effectiveDate = asOfDate == null ? today : asOfDate;
        if (effectiveDate.isAfter(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "asOfDate must not be in the future");
        }
        updateBalances.updateAllBalances(effectiveDate);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(BalanceUpdateInProgressException.class)
    public ResponseEntity<Void> handleUpdateInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
