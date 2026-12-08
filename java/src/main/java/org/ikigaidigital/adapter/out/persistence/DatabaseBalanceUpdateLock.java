package org.ikigaidigital.adapter.out.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import org.ikigaidigital.adapter.out.persistence.repository.TimeDepositRepository;
import org.ikigaidigital.application.BalanceUpdateInProgressException;
import org.ikigaidigital.application.port.out.BalanceUpdateLockPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class DatabaseBalanceUpdateLock implements BalanceUpdateLockPort {
    private final TimeDepositRepository timeDepositRepository;
    private final EntityManager entityManager;
    private final DatabaseKind databaseKind;
    private final int lockTimeoutMillis;

    public DatabaseBalanceUpdateLock(TimeDepositRepository timeDepositRepository,
                                     EntityManager entityManager,
                                     DataSource dataSource,
                                     @Value("${app.update.lock-timeout-ms}") int lockTimeoutMillis) {
        if (lockTimeoutMillis < 1) {
            throw new IllegalArgumentException("Lock timeout must be positive");
        }
        this.timeDepositRepository = timeDepositRepository;
        this.entityManager = entityManager;
        this.databaseKind = DatabaseKind.of(dataSource);
        this.lockTimeoutMillis = lockTimeoutMillis;
    }

    @Override
    public void acquire() {
        try {
            applyLockTimeout();
            timeDepositRepository.findFirstByOrderByIdAsc()
                    .ifPresent(deposit -> entityManager.lock(deposit, LockModeType.PESSIMISTIC_WRITE));
        } catch (PessimisticLockException | LockTimeoutException exception) {
            throw new BalanceUpdateInProgressException(exception);
        }
    }

    // Hibernate ignores the JPA lock-timeout hint for H2 and PostgreSQL, so set the database timeout directly.
    private void applyLockTimeout() {
        String statement = switch (databaseKind) {
            case POSTGRESQL -> "SET LOCAL lock_timeout = '" + lockTimeoutMillis + "ms'";
            case H2 -> "SET LOCK_TIMEOUT " + lockTimeoutMillis;
            case OTHER -> null;
        };
        if (statement != null) {
            entityManager.createNativeQuery(statement).executeUpdate();
        }
    }
}
