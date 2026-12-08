package org.ikigaidigital.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.api.dto.DepositPageResponse;
import org.ikigaidigital.api.dto.TimeDepositResponse;
import org.ikigaidigital.api.dto.WithdrawalResponse;
import org.ikigaidigital.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.persistence.entity.WithdrawalEntity;
import org.ikigaidigital.persistence.repository.TimeDepositRepository;
import org.ikigaidigital.persistence.repository.WithdrawalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
public class TimeDepositService {
    private static final Logger LOGGER = LoggerFactory.getLogger(TimeDepositService.class);
    private static final int PAGE_LOOKAHEAD = 1;
    private static final int FIRST_PAGE_INDEX = 0;
    private static final String LOCK_TIMEOUT_HINT = "jakarta.persistence.lock.timeout";

    private final TimeDepositRepository timeDepositRepository;
    private final WithdrawalRepository withdrawalRepository;
    private final TimeDepositCalculator calculator;
    private final EntityManager entityManager;
    private final int depositUpdateBatchSize;
    private final int lockTimeoutMillis;

    public TimeDepositService(TimeDepositRepository timeDepositRepository,
                              WithdrawalRepository withdrawalRepository,
                              TimeDepositCalculator calculator,
                              EntityManager entityManager,
                              @Value("${app.update.batch-size}") int depositUpdateBatchSize,
                              @Value("${app.update.lock-timeout-ms}") int lockTimeoutMillis) {
        if (depositUpdateBatchSize < 1) {
            throw new IllegalArgumentException("Deposit update batch size must be positive");
        }
        this.timeDepositRepository = timeDepositRepository;
        this.withdrawalRepository = withdrawalRepository;
        this.calculator = calculator;
        this.entityManager = entityManager;
        this.depositUpdateBatchSize = depositUpdateBatchSize;
        this.lockTimeoutMillis = lockTimeoutMillis;
    }

    @Transactional(readOnly = true)
    public DepositPageResponse retrieveDeposits(int afterId, int limit) {
        List<TimeDepositEntity> queryResults = timeDepositRepository
                .findByIdGreaterThanOrderByIdAsc(afterId, PageRequest.of(FIRST_PAGE_INDEX, limit + PAGE_LOOKAHEAD));
        boolean hasNextPage = queryResults.size() > limit;
        List<TimeDepositEntity> deposits = hasNextPage
                ? queryResults.subList(FIRST_PAGE_INDEX, limit)
                : queryResults;
        Map<Integer, List<WithdrawalResponse>> withdrawalsByDepositId = findWithdrawalsByDepositId(deposits);
        List<TimeDepositResponse> responseDeposits = deposits.stream()
                .map(deposit -> toResponse(deposit, withdrawalsByDepositId))
                .toList();
        Integer nextAfterId = hasNextPage ? deposits.get(deposits.size() - PAGE_LOOKAHEAD).getId() : null;

        return new DepositPageResponse(responseDeposits, nextAfterId);
    }

    @Transactional
    public void updateAllBalances(LocalDate asOfDate) {
        long startedAtNanos = System.nanoTime();
        long processedDepositCount = 0;
        boolean completedSuccessfully = false;
        try {
            timeDepositRepository.findFirstByOrderByIdAsc()
                    .ifPresent(deposit -> entityManager.lock(deposit, LockModeType.PESSIMISTIC_WRITE,
                            Map.of(LOCK_TIMEOUT_HINT, lockTimeoutMillis)));
            LocalDate eligibilityCutoff = asOfDate.minusDays(TimeDepositCalculator.MINIMUM_ELIGIBLE_AGE_DAYS);
            LocalDate interestPeriodStart = YearMonth.from(asOfDate).atDay(1);
            LocalDate afterOpenedDate = null;
            Integer afterId = null;

            while (true) {
                List<DepositBalanceUpdate> batch = findBalanceUpdateBatch(
                        eligibilityCutoff, interestPeriodStart, afterOpenedDate, afterId);
                if (batch.isEmpty()) {
                    completedSuccessfully = true;
                    return;
                }

                List<TimeDeposit> deposits = batch.stream()
                        .map(DepositBalanceUpdate::deposit)
                        .toList();
                calculator.updateBalance(deposits, asOfDate);
                updateChangedDeposits(batch);
                DepositBalanceUpdate lastDeposit = batch.get(batch.size() - PAGE_LOOKAHEAD);
                afterOpenedDate = lastDeposit.deposit().getOpenedDate();
                afterId = lastDeposit.deposit().getId();
                processedDepositCount += batch.size();

                entityManager.flush();
                entityManager.clear();
            }
        } finally {
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos);
            if (completedSuccessfully) {
                LOGGER.info("Deposit balance update completed for asOfDate={} after processing {} eligible "
                                + "deposits in {} ms.",
                        asOfDate, processedDepositCount, elapsedMillis);
            } else {
                LOGGER.warn("Deposit balance update failed for asOfDate={} after processing {} eligible "
                                + "deposits in {} ms.",
                        asOfDate, processedDepositCount, elapsedMillis);
            }
        }
    }

    private Map<Integer, List<WithdrawalResponse>> findWithdrawalsByDepositId(List<TimeDepositEntity> deposits) {
        if (deposits.isEmpty()) {
            return Map.of();
        }

        List<Integer> depositIds = deposits.stream()
                .map(TimeDepositEntity::getId)
                .toList();
        Map<Integer, List<WithdrawalResponse>> withdrawalsByDepositId = new HashMap<>();
        for (WithdrawalEntity withdrawal : withdrawalRepository.findByTimeDeposit_IdIn(depositIds)) {
            Integer depositId = withdrawal.getTimeDeposit().getId();
            withdrawalsByDepositId.computeIfAbsent(depositId, ignored -> new ArrayList<>())
                    .add(new WithdrawalResponse(withdrawal.getId(), withdrawal.getAmount(), withdrawal.getDate()));
        }

        return withdrawalsByDepositId;
    }

    private TimeDepositResponse toResponse(TimeDepositEntity deposit,
                                           Map<Integer, List<WithdrawalResponse>> withdrawalsByDepositId) {
        return new TimeDepositResponse(
                deposit.getId(),
                deposit.getPlanType(),
                deposit.getBalance(),
                deposit.getOpenedDate(),
                deposit.getLastInterestAppliedDate(),
                withdrawalsByDepositId.getOrDefault(deposit.getId(), List.of()));
    }

    private List<DepositBalanceUpdate> findBalanceUpdateBatch(LocalDate eligibilityCutoff,
                                                              LocalDate interestPeriodStart,
                                                              LocalDate afterOpenedDate,
                                                              Integer afterId) {
        Pageable pageable = PageRequest.of(FIRST_PAGE_INDEX, depositUpdateBatchSize);
        if (afterOpenedDate == null) {
            return timeDepositRepository.findFirstEligibleBalanceUpdatePage(
                            eligibilityCutoff, interestPeriodStart, pageable)
                    .stream()
                    .map(TimeDepositService::toBalanceUpdate)
                    .toList();
        }

        return timeDepositRepository.findNextEligibleBalanceUpdatePage(
                        eligibilityCutoff, interestPeriodStart, afterOpenedDate, afterId, pageable)
                .stream()
                .map(TimeDepositService::toBalanceUpdate)
                .toList();
    }

    private static DepositBalanceUpdate toBalanceUpdate(TimeDepositEntity entity) {
        double balance = entity.getBalance().doubleValue();
        LocalDate lastInterestAppliedDate = entity.getLastInterestAppliedDate();
        TimeDeposit deposit = new TimeDeposit(
                entity.getId(),
                entity.getPlanType(),
                balance,
                entity.getOpenedDate(),
                lastInterestAppliedDate);

        return new DepositBalanceUpdate(entity, deposit, balance, lastInterestAppliedDate);
    }

    private void updateChangedDeposits(List<DepositBalanceUpdate> candidates) {
        for (DepositBalanceUpdate candidate : candidates) {
            TimeDeposit deposit = candidate.deposit();
            boolean balanceChanged = Double.compare(candidate.originalBalance(), deposit.getBalance()) != 0;
            boolean appliedDateChanged = !Objects.equals(
                    candidate.originalLastInterestAppliedDate(), deposit.getLastInterestAppliedDate());
            if (balanceChanged || appliedDateChanged) {
                candidate.entity().setBalance(BigDecimal.valueOf(deposit.getBalance()));
                candidate.entity().setLastInterestAppliedDate(deposit.getLastInterestAppliedDate());
            }
        }
    }

    private record DepositBalanceUpdate(TimeDepositEntity entity,
                                        TimeDeposit deposit,
                                        double originalBalance,
                                        LocalDate originalLastInterestAppliedDate) {
    }
}
