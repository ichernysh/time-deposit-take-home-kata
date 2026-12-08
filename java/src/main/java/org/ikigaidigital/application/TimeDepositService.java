package org.ikigaidigital.application;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.TimeDepositPage;
import org.ikigaidigital.application.port.in.TimeDepositView;
import org.ikigaidigital.application.port.in.UpdateBalancesUseCase;
import org.ikigaidigital.application.port.out.BalanceUpdatePort;
import org.ikigaidigital.application.port.out.DepositCursor;
import org.ikigaidigital.application.port.out.InterestCandidateQuery;
import org.ikigaidigital.application.port.out.LoadTimeDepositsPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class TimeDepositService implements RetrieveTimeDepositsUseCase, UpdateBalancesUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(TimeDepositService.class);

    private final LoadTimeDepositsPort loadTimeDepositsPort;
    private final BalanceUpdatePort balanceUpdatePort;
    private final TimeDepositCalculator calculator;
    private final int batchSize;

    public TimeDepositService(LoadTimeDepositsPort loadTimeDepositsPort,
                              BalanceUpdatePort balanceUpdatePort,
                              TimeDepositCalculator calculator,
                              @Value("${app.update.batch-size}") int batchSize) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("Deposit update batch size must be positive");
        }
        this.loadTimeDepositsPort = loadTimeDepositsPort;
        this.balanceUpdatePort = balanceUpdatePort;
        this.calculator = calculator;
        this.batchSize = batchSize;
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
    public void updateAllBalances(LocalDate asOfDate) {
        long startedAtNanos = System.nanoTime();
        long processedDepositCount = 0;
        try {
            balanceUpdatePort.lockBalanceUpdates();
            InterestCandidateQuery query = new InterestCandidateQuery(
                    asOfDate.minusDays(TimeDepositCalculator.MINIMUM_ELIGIBLE_AGE_DAYS),
                    YearMonth.from(asOfDate).atDay(1));
            DepositCursor cursor = null;
            List<TimeDeposit> batch;
            while (!(batch = balanceUpdatePort.loadInterestCandidates(query, cursor, batchSize)).isEmpty()) {
                calculator.updateBalance(batch, asOfDate);
                balanceUpdatePort.saveBalances(batch);
                cursor = DepositCursor.after(batch.get(batch.size() - 1));
                processedDepositCount += batch.size();
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Deposit balance update failed for asOfDate={} after processing {} eligible deposits in {} ms.",
                    asOfDate, processedDepositCount, elapsedMillisSince(startedAtNanos));
            throw exception;
        }
        LOGGER.info("Deposit balance update processed {} eligible deposits for asOfDate={} in {} ms.",
                processedDepositCount, asOfDate, elapsedMillisSince(startedAtNanos));
    }

    private static long elapsedMillisSince(long startedAtNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos);
    }
}
