package org.ikigaidigital.adapter.out.persistence;

import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.adapter.out.persistence.entity.WithdrawalEntity;
import org.ikigaidigital.adapter.out.persistence.repository.TimeDepositRepository;
import org.ikigaidigital.adapter.out.persistence.repository.WithdrawalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

@Component
@Profile("local")
public class DatabaseSeeder implements ApplicationRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseSeeder.class);
    private static final String LOCAL_H2_URL_PREFIX = "jdbc:h2:";
    private static final int FIRST_DEPOSIT_ID = 1;
    private static final int SECOND_DEPOSIT_ID = 2;
    private static final int THIRD_DEPOSIT_ID = 3;
    private static final int FIRST_WITHDRAWAL_ID = 1;
    private static final int SECOND_WITHDRAWAL_ID = 2;
    private static final int SAMPLE_DEPOSIT_COUNT = 3;
    private static final LocalDate SAMPLE_OPENED_DATE = LocalDate.of(2024, 1, 1);
    private static final int SEED_BATCH_SIZE = 1_000;
    private static final long OPENED_DATE_RANGE_DAYS = 3_650;
    private static final BigDecimal GENERATED_BALANCE = new BigDecimal("1000.00");
    private static final String BASIC_PLAN = "basic";
    private static final String STUDENT_PLAN = "student";
    private static final String PREMIUM_PLAN = "premium";
    private static final List<String> SEEDED_PLAN_TYPES = List.of(BASIC_PLAN, STUDENT_PLAN, PREMIUM_PLAN);
    private static final String INSERT_DEPOSIT_SQL = """
            INSERT INTO timeDeposits (id, planType, balance, openedDate, lastInterestAppliedDate)
            VALUES (?, ?, ?, ?, ?)
            """;

    private final TimeDepositRepository timeDepositRepository;
    private final WithdrawalRepository withdrawalRepository;
    private final JdbcTemplate jdbcTemplate;
    private final int targetDepositCount;
    private final String datasourceUrl;

    public DatabaseSeeder(TimeDepositRepository timeDepositRepository,
                          WithdrawalRepository withdrawalRepository,
                          JdbcTemplate jdbcTemplate,
                          @Value("${app.seed.target-deposit-count}") int targetDepositCount,
                          @Value("${spring.datasource.url}") String datasourceUrl) {
        if (targetDepositCount < SAMPLE_DEPOSIT_COUNT) {
            throw new IllegalArgumentException("Seed target must include all sample deposits");
        }
        this.timeDepositRepository = timeDepositRepository;
        this.withdrawalRepository = withdrawalRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.targetDepositCount = targetDepositCount;
        this.datasourceUrl = datasourceUrl;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!datasourceUrl.startsWith(LOCAL_H2_URL_PREFIX)) {
            LOGGER.warn("Skipping the destructive local seeder: datasource is not a local H2 database.");
            return;
        }
        clearLocalDatabase();
        seedSampleDeposits();
        seedGeneratedDeposits();
        seedSampleWithdrawals();
    }

    private void clearLocalDatabase() {
        LOGGER.info("Clearing local deposits and withdrawals before seeding.");
        withdrawalRepository.deleteAllInBatch();
        timeDepositRepository.deleteAllInBatch();
    }

    private void seedSampleDeposits() {
        timeDepositRepository.saveAll(List.of(
                new TimeDepositEntity(FIRST_DEPOSIT_ID, BASIC_PLAN,
                        new BigDecimal("1000.00"), SAMPLE_OPENED_DATE, null),
                new TimeDepositEntity(SECOND_DEPOSIT_ID, STUDENT_PLAN,
                        new BigDecimal("2000.00"), SAMPLE_OPENED_DATE, null),
                new TimeDepositEntity(THIRD_DEPOSIT_ID, PREMIUM_PLAN,
                        new BigDecimal("3000.00"), SAMPLE_OPENED_DATE, null)
        ));
    }

    private void seedGeneratedDeposits() {
        int generatedCount = targetDepositCount - SAMPLE_DEPOSIT_COUNT;
        LOGGER.info("Adding {} deposits to reach the local seed target of {}.", generatedCount, targetDepositCount);
        long nextId = SAMPLE_DEPOSIT_COUNT + 1;
        int insertedCount = 0;
        while (insertedCount < generatedCount) {
            int batchSize = Math.min(SEED_BATCH_SIZE, generatedCount - insertedCount);
            insertDepositBatch(nextId, batchSize);
            nextId += batchSize;
            insertedCount += batchSize;
        }
        LOGGER.info("Finished adding {} local deposits.", insertedCount);
    }

    private void insertDepositBatch(long firstId, int batchSize) {
        jdbcTemplate.batchUpdate(INSERT_DEPOSIT_SQL, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(@NonNull PreparedStatement statement, int row) throws SQLException {
                long id = firstId + row;
                statement.setInt(1, Math.toIntExact(id));
                statement.setString(2, planTypeFor(id));
                statement.setBigDecimal(3, GENERATED_BALANCE);
                statement.setDate(4, Date.valueOf(openedDateFor(id)));
                statement.setNull(5, Types.DATE);
            }

            @Override
            public int getBatchSize() {
                return batchSize;
            }
        });
    }

    private static String planTypeFor(long id) {
        int planIndex = Math.floorMod(id, SEEDED_PLAN_TYPES.size());
        return SEEDED_PLAN_TYPES.get(planIndex);
    }

    private static LocalDate openedDateFor(long id) {
        return LocalDate.now().minusDays(Math.floorMod(id, OPENED_DATE_RANGE_DAYS));
    }

    private void seedSampleWithdrawals() {
        withdrawalRepository.saveAll(List.of(
                new WithdrawalEntity(FIRST_WITHDRAWAL_ID,
                        timeDepositRepository.getReferenceById(FIRST_DEPOSIT_ID),
                        new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)),
                new WithdrawalEntity(SECOND_WITHDRAWAL_ID,
                        timeDepositRepository.getReferenceById(SECOND_DEPOSIT_ID),
                        new BigDecimal("50.00"), LocalDate.of(2024, 1, 20))
        ));
    }
}
