package org.ikigaidigital.application;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.application.model.TimeDepositPage;
import org.ikigaidigital.application.model.TimeDepositView;
import org.ikigaidigital.application.port.in.UpdateBalancesUseCase;
import org.ikigaidigital.application.port.out.BalanceUpdateLockPort;
import org.ikigaidigital.application.port.out.BalanceUpdatePort;
import org.ikigaidigital.application.port.out.LoadTimeDepositsPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class TimeDepositService implements RetrieveTimeDepositsUseCase, UpdateBalancesUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(TimeDepositService.class);
    private static final int BEFORE_FIRST_ID = Integer.MIN_VALUE;

    private final LoadTimeDepositsPort loadTimeDepositsPort;
    private final BalanceUpdatePort balanceUpdatePort;
    private final BalanceUpdateLockPort balanceUpdateLock;
    private final TimeDepositCalculator calculator;
    private final Clock clock;
    private final int batchSize;

    public TimeDepositService(LoadTimeDepositsPort loadTimeDepositsPort,
                              BalanceUpdatePort balanceUpdatePort,
                              BalanceUpdateLockPort balanceUpdateLock,
                              TimeDepositCalculator calculator,
                              Clock clock,
                              @Value("${app.update.batch-size}") int batchSize) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("Deposit update batch size must be positive");
        }
        this.loadTimeDepositsPort = loadTimeDepositsPort;
        this.balanceUpdatePort = balanceUpdatePort;
        this.balanceUpdateLock = balanceUpdateLock;
        this.calculator = calculator;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    @Override
    @Transactional(readOnly = true)
    public TimeDepositPage retrieveFirstPage(int limit) {
        return retrieveDeposits(BEFORE_FIRST_ID, limit);
    }

    @Override
    @Transactional(readOnly = true)
    public TimeDepositPage retrieveDeposits(int afterId, int limit) {
        List<TimeDepositView> candidates = loadTimeDepositsPort.loadDepositsAfter(afterId, limit + 1);
        if (candidates.size() <= limit) {
            return new TimeDepositPage(candidates, null);
        }

        List<TimeDepositView> deposits = List.copyOf(candidates.subList(0, limit));
        return new TimeDepositPage(deposits, deposits.get(limit - 1).id());
    }

    @Override
    @Transactional
    public void updateAllBalancesAsOfToday() {
        updateAllBalances(LocalDate.now(clock));
    }

    @Override
    @Transactional
    public void updateAllBalances(LocalDate asOfDate) {
        long startedAtNanos = System.nanoTime();
        long processedDepositCount = 0;
        try {
            balanceUpdateLock.acquire();
            int afterId = BEFORE_FIRST_ID;
            List<TimeDeposit> batch;
            while (!(batch = balanceUpdatePort.loadBatchAfter(afterId, batchSize)).isEmpty()) {
                calculator.updateBalance(batch, asOfDate);
                balanceUpdatePort.saveBalances(batch);
                afterId = batch.get(batch.size() - 1).getId();
                processedDepositCount += batch.size();
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Deposit balance update failed for asOfDate={} after processing {} deposits in {} ms.",
                    asOfDate, processedDepositCount, elapsedMillisSince(startedAtNanos));
            throw exception;
        }
        LOGGER.info("Deposit balance update processed {} deposits for asOfDate={} in {} ms.",
                processedDepositCount, asOfDate, elapsedMillisSince(startedAtNanos));
    }

    private static long elapsedMillisSince(long startedAtNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos);
    }
}
