package org.ikigaidigital.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.ikigaidigital.adapter.in.web.dto.DepositPageResponse;
import org.ikigaidigital.application.BalanceUpdateInProgressException;
import org.ikigaidigital.application.model.TimeDepositPage;
import org.ikigaidigital.application.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.UpdateBalancesUseCase;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Time deposits")
@RestController
@RequestMapping("/api/time-deposits")
public class TimeDepositController {
    private static final String DEFAULT_PAGE_SIZE = "100";
    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 500;

    private final RetrieveTimeDepositsUseCase retrieveTimeDeposits;
    private final UpdateBalancesUseCase updateBalances;

    public TimeDepositController(RetrieveTimeDepositsUseCase retrieveTimeDeposits,
                                 UpdateBalancesUseCase updateBalances) {
        this.retrieveTimeDeposits = retrieveTimeDeposits;
        this.updateBalances = updateBalances;
    }

    @Operation(summary = "Retrieve all time deposits",
            description = "Returns deposits ordered by id, each with its withdrawals. Follow nextAfterId "
                    + "until it is null to read every deposit.")
    @ApiResponse(responseCode = "200", description = "One page of deposits")
    @ApiResponse(responseCode = "400", description = "limit is outside 1-500", content = @Content)
    @GetMapping
    public DepositPageResponse retrieveDeposits(
            @Parameter(description = "Return deposits with an id greater than this value; omit it to start "
                    + "from the first deposit")
            @RequestParam(required = false) Integer afterId,
            @Parameter(description = "Maximum number of deposits in the page (1-500)")
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) @Min(MIN_PAGE_SIZE) @Max(MAX_PAGE_SIZE) int limit) {
        TimeDepositPage page = afterId == null
                ? retrieveTimeDeposits.retrieveFirstPage(limit)
                : retrieveTimeDeposits.retrieveDeposits(afterId, limit);
        return DepositPageResponse.from(page);
    }

    @Operation(summary = "Update the balances of all time deposits",
            description = "Adds one month of interest to every deposit that earns it on the as-of date. "
                    + "Each call adds interest again.")
    @ApiResponse(responseCode = "204", description = "Balances updated")
    @ApiResponse(responseCode = "409", description = "Another balance update still holds the lock after the "
            + "configured timeout", content = @Content)
    @PostMapping("/update-balances")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateBalances(
            @Parameter(description = "As-of date in ISO-8601 format (yyyy-MM-dd). Defaults to today.",
                    example = "2024-02-15")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate) {
        if (asOfDate == null) {
            updateBalances.updateAllBalancesAsOfToday();
        } else {
            updateBalances.updateAllBalances(asOfDate);
        }
    }

    @ExceptionHandler(BalanceUpdateInProgressException.class)
    public ResponseEntity<Void> handleUpdateInProgress() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
