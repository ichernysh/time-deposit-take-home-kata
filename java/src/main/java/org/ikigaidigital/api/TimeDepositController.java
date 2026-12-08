package org.ikigaidigital.api;

import jakarta.persistence.PessimisticLockException;
import jakarta.persistence.LockTimeoutException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.ikigaidigital.api.dto.DepositPageResponse;
import org.ikigaidigital.service.TimeDepositService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/time-deposits")
public class TimeDepositController {
    private static final String DEFAULT_PAGE_SIZE = "100";
    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 500;
    private static final String DEFAULT_AFTER_ID = "0";

    private final TimeDepositService timeDepositService;

    public TimeDepositController(TimeDepositService timeDepositService) {
        this.timeDepositService = timeDepositService;
    }

    @GetMapping
    public DepositPageResponse retrieveDeposits(
            @RequestParam(defaultValue = DEFAULT_AFTER_ID) int afterId,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) @Min(MIN_PAGE_SIZE) @Max(MAX_PAGE_SIZE) int limit) {
        return timeDepositService.retrieveDeposits(afterId, limit);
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
        timeDepositService.updateAllBalances(effectiveDate);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler({PessimisticLockException.class, LockTimeoutException.class})
    public ResponseEntity<Void> handleUpdateInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
