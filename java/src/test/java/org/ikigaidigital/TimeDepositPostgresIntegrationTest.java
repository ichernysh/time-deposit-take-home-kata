package org.ikigaidigital;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.ikigaidigital.adapter.out.persistence.DatabaseSeeder;
import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.adapter.out.persistence.entity.WithdrawalEntity;
import org.ikigaidigital.adapter.out.persistence.repository.TimeDepositRepository;
import org.ikigaidigital.adapter.out.persistence.repository.WithdrawalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.update.batch-size=2",
        "app.update.lock-timeout-ms=1000"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class TimeDepositPostgresIntegrationTest {
    private static final LocalDate OPENED_DATE = LocalDate.of(2024, 1, 1);
    private static final String AS_OF_DATE = "2024-02-15";
    private static final int LOCK_WAIT_SECONDS = 5;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TimeDepositRepository timeDepositRepository;

    @Autowired
    private WithdrawalRepository withdrawalRepository;

    @Autowired
    private DatabaseSeeder databaseSeeder;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void seedDeposits() {
        withdrawalRepository.deleteAllInBatch();
        timeDepositRepository.deleteAllInBatch();
        timeDepositRepository.saveAll(List.of(
                new TimeDepositEntity(1, "basic", new BigDecimal("1000.00"), OPENED_DATE, null),
                new TimeDepositEntity(2, "student", new BigDecimal("2000.00"), OPENED_DATE, null),
                new TimeDepositEntity(3, "premium", new BigDecimal("3000.00"), OPENED_DATE, null),
                new TimeDepositEntity(4, "basic", new BigDecimal("342.00"), OPENED_DATE, null)));
        withdrawalRepository.save(new WithdrawalEntity(
                1, timeDepositRepository.getReferenceById(1), new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)));
    }

    @Test
    void localSeederLeavesPostgresUntouched() {
        databaseSeeder.run(new DefaultApplicationArguments());

        assertThat(timeDepositRepository.count()).isEqualTo(4);
        assertThat(withdrawalRepository.count()).isEqualTo(1);
    }

    @Test
    void updateBalances_persistsLiteralBalancesAcrossBatches() throws Exception {
        mockMvc.perform(post("/api/time-deposits/update-balances").param("asOfDate", AS_OF_DATE))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/time-deposits").param("limit", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deposits[0].balance").value(1000.83))
                .andExpect(jsonPath("$.deposits[0].lastInterestAppliedDate").value(AS_OF_DATE))
                .andExpect(jsonPath("$.deposits[0].withdrawals[0].amount").value(25.00))
                .andExpect(jsonPath("$.deposits[1].balance").value(2005.00))
                .andExpect(jsonPath("$.deposits[2].balance").value(3000.00))
                .andExpect(jsonPath("$.deposits[2].lastInterestAppliedDate").isEmpty())
                .andExpect(jsonPath("$.deposits[3].balance").value(342.28))
                .andExpect(jsonPath("$.nextAfterId").isEmpty());
    }

    @Test
    @Timeout(value = LOCK_WAIT_SECONDS * 2, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void updateBalances_returnsConflictWhenTheLockOutlivesTheTimeout() throws Exception {
        CountDownLatch lockHeld = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        try {
            Future<?> lockHolder = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
                TimeDepositEntity firstDeposit = timeDepositRepository.findFirstByOrderByIdAsc().orElseThrow();
                entityManager.lock(firstDeposit, LockModeType.PESSIMISTIC_WRITE);
                lockHeld.countDown();
                awaitUninterruptibly(releaseLock);
            }));
            assertThat(lockHeld.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();

            mockMvc.perform(post("/api/time-deposits/update-balances").param("asOfDate", AS_OF_DATE))
                    .andExpect(status().isConflict());

            releaseLock.countDown();
            lockHolder.get(LOCK_WAIT_SECONDS, TimeUnit.SECONDS);
        } finally {
            releaseLock.countDown();
            executor.shutdownNow();
        }
    }

    private static void awaitUninterruptibly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while holding the database lock", exception);
        }
    }
}
