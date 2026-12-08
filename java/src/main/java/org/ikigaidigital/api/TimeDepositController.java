package org.ikigaidigital.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.ikigaidigital.api.dto.DepositPageResponse;
import org.ikigaidigital.service.TimeDepositService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Validated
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
        LocalDate effectiveDate = asOfDate == null ? LocalDate.now() : asOfDate;
        timeDepositService.updateAllBalances(effectiveDate);
        return ResponseEntity.noContent().build();
    }
}
