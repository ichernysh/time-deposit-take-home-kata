package org.ikigaidigital;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.adapter.out.persistence.repository.TimeDepositRepository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

final class RowLockHolder implements AutoCloseable {
    private static final int WAIT_SECONDS = 5;

    private final CountDownLatch lockHeld = new CountDownLatch(1);
    private final CountDownLatch releaseLock = new CountDownLatch(1);
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Future<?> holder;

    private RowLockHolder(PlatformTransactionManager transactionManager,
                          TimeDepositRepository timeDepositRepository,
                          EntityManager entityManager) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        holder = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
            TimeDepositEntity firstDeposit = timeDepositRepository.findFirstByOrderByIdAsc().orElseThrow();
            entityManager.lock(firstDeposit, LockModeType.PESSIMISTIC_WRITE);
            lockHeld.countDown();
            awaitRelease();
        }));
    }

    static RowLockHolder lockFirstDeposit(PlatformTransactionManager transactionManager,
                                          TimeDepositRepository timeDepositRepository,
                                          EntityManager entityManager) throws InterruptedException {
        RowLockHolder lock = new RowLockHolder(transactionManager, timeDepositRepository, entityManager);
        if (!lock.lockHeld.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
            lock.close();
            throw new IllegalStateException("Could not lock the first deposit row");
        }
        return lock;
    }

    void release() throws Exception {
        releaseLock.countDown();
        holder.get(WAIT_SECONDS, TimeUnit.SECONDS);
    }

    @Override
    public void close() {
        releaseLock.countDown();
        executor.shutdownNow();
    }

    private void awaitRelease() {
        try {
            releaseLock.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while holding the database lock", exception);
        }
    }
}
