package org.ikigaidigital;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.ikigaidigital.adapter.out.persistence.DatabaseSeeder;
import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.adapter.out.persistence.repository.TimeDepositRepository;
import org.ikigaidigital.adapter.out.persistence.repository.WithdrawalRepository;
import org.ikigaidigital.application.TimeDepositService;
import org.ikigaidigital.interest.InterestPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:time-deposit-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.seed.target-deposit-count=1005",
        "app.update.batch-size=500",
        "app.update.lock-timeout-ms=1000"
})
@AutoConfigureMockMvc
class TimeDepositApiIntegrationTest {
    private static final LocalDate AS_OF_DATE = LocalDate.of(2024, 2, 15);
    private static final LocalDate SECOND_CALL_DATE = LocalDate.of(2024, 2, 29);
    private static final LocalDate BATCH_TEST_AS_OF_DATE = LocalDate.of(2020, 1, 1);
    private static final LocalDate ELIGIBLE_OPENED_DATE = BATCH_TEST_AS_OF_DATE.minusDays(
            InterestPolicy.MINIMUM_ELIGIBLE_AGE_DAYS + 1);
    private static final LocalDate NOT_YET_ELIGIBLE_OPENED_DATE = BATCH_TEST_AS_OF_DATE.minusDays(
            InterestPolicy.MINIMUM_ELIGIBLE_AGE_DAYS);
    private static final BigDecimal BATCH_TEST_INITIAL_BALANCE = new BigDecimal("1200.00");
    private static final BigDecimal BATCH_TEST_UPDATED_BALANCE = new BigDecimal("1201.00");
    private static final BigDecimal MODIFIED_SAMPLE_BALANCE = new BigDecimal("9999.99");
    private static final BigDecimal FIRST_MONTH_UPDATED_BALANCE = new BigDecimal("1000.83");
    private static final BigDecimal SECOND_MONTH_UPDATED_BALANCE = new BigDecimal("1001.66");
    private static final int TEST_SEED_TARGET_DEPOSIT_COUNT = 1_005;
    private static final int FIRST_BATCH_TEST_DEPOSIT_ID = 10_000;
    private static final int BATCH_TEST_DEPOSIT_COUNT = 501;
    private static final int NOT_YET_ELIGIBLE_DEPOSIT_ID = 20_000;
    private static final int EXTRA_DEPOSIT_ID = 30_000;
    private static final int SEEDED_WITHDRAWAL_COUNT = 2;
    private static final int LOCK_WAIT_SECONDS = 5;
    private static final long LOCK_CONTENTION_PROBE_MILLISECONDS = 100;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TimeDepositRepository timeDepositRepository;

    @Autowired
    private WithdrawalRepository withdrawalRepository;

    @Autowired
    private DatabaseSeeder databaseSeeder;

    @Autowired
    private TimeDepositService timeDepositService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void resetToSeedData() {
        withdrawalRepository.deleteAllInBatch();
        timeDepositRepository.deleteAllInBatch();
        databaseSeeder.run(new DefaultApplicationArguments());
    }

    @Test
    void localSeederFillsDatabaseToConfiguredTargetAcrossBatches() {
        assertThat(timeDepositRepository.findById(TEST_SEED_TARGET_DEPOSIT_COUNT)).isPresent();
    }

    @Test
    void localSeederKeepsExistingData() {
        TimeDepositEntity firstDeposit = timeDepositRepository.findById(1).orElseThrow();
        firstDeposit.setBalance(MODIFIED_SAMPLE_BALANCE);
        timeDepositRepository.save(firstDeposit);
        timeDepositRepository.save(new TimeDepositEntity(
                EXTRA_DEPOSIT_ID, "basic", BATCH_TEST_INITIAL_BALANCE, ELIGIBLE_OPENED_DATE, null));

        databaseSeeder.run(new DefaultApplicationArguments());

        assertThat(timeDepositRepository.count()).isEqualTo(TEST_SEED_TARGET_DEPOSIT_COUNT + 1);
        assertThat(timeDepositRepository.findById(EXTRA_DEPOSIT_ID)).isPresent();
        assertThat(timeDepositRepository.findById(1).orElseThrow().getBalance())
                .isEqualByComparingTo(MODIFIED_SAMPLE_BALANCE);
        assertThat(withdrawalRepository.count()).isEqualTo(SEEDED_WITHDRAWAL_COUNT);
    }

    @Test
    void retrieveDeposits_returnsBoundedCursorPagesAndWithdrawals() throws Exception {
        mockMvc.perform(get("/api/time-deposits").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deposits.length()").value(2))
                .andExpect(jsonPath("$.deposits[0].id").value(1))
                .andExpect(jsonPath("$.deposits[0].planType").value("basic"))
                .andExpect(jsonPath("$.deposits[0].withdrawals[0].amount").value(25.00))
                .andExpect(jsonPath("$.nextAfterId").value(2));

        mockMvc.perform(get("/api/time-deposits").param("afterId", "2").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deposits.length()").value(2))
                .andExpect(jsonPath("$.deposits[0].id").value(3))
                .andExpect(jsonPath("$.deposits[1].id").value(4))
                .andExpect(jsonPath("$.nextAfterId").value(4));
    }

    @Test
    void updateBalances_usesRequestedDateAndPersistsTheCalculatorResult() throws Exception {
        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .param("asOfDate", AS_OF_DATE.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/time-deposits").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deposits[0].balance").value(1000.83))
                .andExpect(jsonPath("$.deposits[0].lastInterestAppliedDate").value("2024-02-15"));
    }

    @Test
    void updateBalances_addsOneMonthOfInterestOnEveryCall() throws Exception {
        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .param("asOfDate", AS_OF_DATE.toString()))
                .andExpect(status().isNoContent());

        TimeDepositEntity afterFirstCall = timeDepositRepository.findById(1).orElseThrow();
        assertThat(afterFirstCall.getBalance()).isEqualByComparingTo(FIRST_MONTH_UPDATED_BALANCE);
        assertThat(afterFirstCall.getLastInterestAppliedDate()).isEqualTo(AS_OF_DATE);

        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .param("asOfDate", SECOND_CALL_DATE.toString()))
                .andExpect(status().isNoContent());

        TimeDepositEntity afterSecondCall = timeDepositRepository.findById(1).orElseThrow();
        assertThat(afterSecondCall.getBalance()).isEqualByComparingTo(SECOND_MONTH_UPDATED_BALANCE);
        assertThat(afterSecondCall.getLastInterestAppliedDate()).isEqualTo(SECOND_CALL_DATE);
    }

    @Test
    void updateBalances_withoutDateUsesToday() throws Exception {
        mockMvc.perform(post("/api/time-deposits/update-balances"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/time-deposits").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deposits[0].lastInterestAppliedDate").value(LocalDate.now().toString()));
    }

    @Test
    void updateBalances_processesAllDepositsAcrossBatchesAndLeavesThirtyDayDepositsUnchanged() {
        var eligibleIds = IntStream.range(FIRST_BATCH_TEST_DEPOSIT_ID,
                        FIRST_BATCH_TEST_DEPOSIT_ID + BATCH_TEST_DEPOSIT_COUNT)
                .boxed()
                .toList();
        var eligibleDeposits = eligibleIds.stream()
                .map(id -> new TimeDepositEntity(id, "basic", BATCH_TEST_INITIAL_BALANCE,
                        ELIGIBLE_OPENED_DATE, null))
                .toList();
        timeDepositRepository.saveAll(eligibleDeposits);
        timeDepositRepository.save(new TimeDepositEntity(
                NOT_YET_ELIGIBLE_DEPOSIT_ID,
                "basic",
                BATCH_TEST_INITIAL_BALANCE,
                NOT_YET_ELIGIBLE_OPENED_DATE,
                null));
        timeDepositRepository.flush();

        timeDepositService.updateAllBalances(BATCH_TEST_AS_OF_DATE);

        assertThat(timeDepositRepository.findAllById(eligibleIds))
                .hasSize(BATCH_TEST_DEPOSIT_COUNT)
                .allSatisfy(deposit -> {
                    assertThat(deposit.getBalance()).isEqualByComparingTo(BATCH_TEST_UPDATED_BALANCE);
                    assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(BATCH_TEST_AS_OF_DATE);
                });
        TimeDepositEntity notYetEligible = timeDepositRepository.findById(NOT_YET_ELIGIBLE_DEPOSIT_ID)
                .orElseThrow();
        assertThat(notYetEligible.getBalance()).isEqualByComparingTo(BATCH_TEST_INITIAL_BALANCE);
        assertThat(notYetEligible.getLastInterestAppliedDate()).isNull();
    }

    @Test
    void updateBalances_waitsForTheDatabaseRowLock() throws Exception {
        CountDownLatch lockHeld = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        CountDownLatch updateStarted = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        try {
            Future<?> lockHolder = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
                TimeDepositEntity firstDeposit = timeDepositRepository.findFirstByOrderByIdAsc().orElseThrow();
                entityManager.lock(firstDeposit, LockModeType.PESSIMISTIC_WRITE);
                assertThat(firstDeposit.getId()).isEqualTo(1);
                lockHeld.countDown();
                await(releaseLock);
            }));
            assertThat(lockHeld.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();

            Future<?> update = executor.submit(() -> {
                updateStarted.countDown();
                timeDepositService.updateAllBalances(AS_OF_DATE);
            });
            assertThat(updateStarted.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> update.get(LOCK_CONTENTION_PROBE_MILLISECONDS, TimeUnit.MILLISECONDS))
                    .isInstanceOf(TimeoutException.class);

            releaseLock.countDown();
            lockHolder.get(LOCK_WAIT_SECONDS, TimeUnit.SECONDS);
            update.get(LOCK_WAIT_SECONDS, TimeUnit.SECONDS);
        } finally {
            releaseLock.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void updateBalances_returnsConflictWhenTheRowLockIsNotReleasedInTime() throws Exception {
        CountDownLatch lockHeld = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        try {
            Future<?> lockHolder = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
                TimeDepositEntity firstDeposit = timeDepositRepository.findFirstByOrderByIdAsc().orElseThrow();
                entityManager.lock(firstDeposit, LockModeType.PESSIMISTIC_WRITE);
                lockHeld.countDown();
                await(releaseLock);
            }));
            assertThat(lockHeld.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();

            mockMvc.perform(post("/api/time-deposits/update-balances").param("asOfDate", "2024-02-15"))
                    .andExpect(status().isConflict());

            releaseLock.countDown();
            lockHolder.get(LOCK_WAIT_SECONDS, TimeUnit.SECONDS);
        } finally {
            releaseLock.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void openApiContract_exposesExactlyTheTwoEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Time Deposit API"))
                .andExpect(jsonPath("$.paths.length()").value(2))
                .andExpect(jsonPath("$.paths['/api/time-deposits'].get").exists())
                .andExpect(jsonPath("$.paths['/api/time-deposits/update-balances'].post.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/time-deposits/update-balances'].post.responses['200']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/time-deposits/update-balances'].post.responses['409']").exists());
    }

    @Test
    void retrieveDeposits_rejectsOutOfRangeLimit() throws Exception {
        mockMvc.perform(get("/api/time-deposits").param("limit", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/time-deposits").param("limit", "501"))
                .andExpect(status().isBadRequest());
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while holding the database lock", exception);
        }
    }
}
