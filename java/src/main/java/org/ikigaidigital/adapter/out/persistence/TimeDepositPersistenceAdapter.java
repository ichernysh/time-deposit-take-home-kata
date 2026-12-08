package org.ikigaidigital.adapter.out.persistence;

import jakarta.persistence.EntityManager;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.adapter.out.persistence.entity.WithdrawalEntity;
import org.ikigaidigital.adapter.out.persistence.repository.TimeDepositRepository;
import org.ikigaidigital.adapter.out.persistence.repository.WithdrawalRepository;
import org.ikigaidigital.application.model.TimeDepositView;
import org.ikigaidigital.application.model.WithdrawalView;
import org.ikigaidigital.application.port.out.BalanceUpdatePort;
import org.ikigaidigital.application.port.out.LoadTimeDepositsPort;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class TimeDepositPersistenceAdapter implements LoadTimeDepositsPort, BalanceUpdatePort {
    private static final int FIRST_PAGE = 0;
    private static final int BALANCE_SCALE = 2;

    private final TimeDepositRepository timeDepositRepository;
    private final WithdrawalRepository withdrawalRepository;
    private final EntityManager entityManager;

    public TimeDepositPersistenceAdapter(TimeDepositRepository timeDepositRepository,
                                         WithdrawalRepository withdrawalRepository,
                                         EntityManager entityManager) {
        this.timeDepositRepository = timeDepositRepository;
        this.withdrawalRepository = withdrawalRepository;
        this.entityManager = entityManager;
    }

    @Override
    public List<TimeDepositView> loadDepositsAfter(int afterId, int maxResults) {
        List<TimeDepositEntity> deposits = timeDepositRepository.findByIdGreaterThanOrderByIdAsc(
                afterId, PageRequest.of(FIRST_PAGE, maxResults));
        Map<Integer, List<WithdrawalView>> withdrawalsByDepositId = loadWithdrawals(deposits);
        return deposits.stream()
                .map(deposit -> toView(deposit, withdrawalsByDepositId.getOrDefault(deposit.getId(), List.of())))
                .toList();
    }

    @Override
    public List<TimeDeposit> loadBatchAfter(int afterId, int limit) {
        return timeDepositRepository.findByIdGreaterThanOrderByIdAsc(afterId, PageRequest.of(FIRST_PAGE, limit))
                .stream()
                .map(TimeDepositPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public void saveBalances(List<TimeDeposit> deposits) {
        for (TimeDeposit deposit : deposits) {
            TimeDepositEntity entity = entityManager.getReference(TimeDepositEntity.class, deposit.getId());
            entity.setBalance(BigDecimal.valueOf(deposit.getBalance()).setScale(BALANCE_SCALE, RoundingMode.HALF_UP));
            entity.setLastInterestAppliedDate(deposit.getLastInterestAppliedDate());
        }
        entityManager.flush();
        entityManager.clear();
    }

    private Map<Integer, List<WithdrawalView>> loadWithdrawals(List<TimeDepositEntity> deposits) {
        if (deposits.isEmpty()) {
            return Map.of();
        }

        List<Integer> depositIds = deposits.stream()
                .map(TimeDepositEntity::getId)
                .toList();
        return withdrawalRepository.findByTimeDepositIdInOrderByDateAscIdAsc(depositIds).stream()
                .collect(Collectors.groupingBy(
                        withdrawal -> withdrawal.getTimeDeposit().getId(),
                        Collectors.mapping(TimeDepositPersistenceAdapter::toView, Collectors.toList())));
    }

    private static TimeDepositView toView(TimeDepositEntity deposit, List<WithdrawalView> withdrawals) {
        return new TimeDepositView(
                deposit.getId(),
                deposit.getPlanType(),
                deposit.getBalance(),
                deposit.getOpenedDate(),
                deposit.getLastInterestAppliedDate(),
                withdrawals);
    }

    private static WithdrawalView toView(WithdrawalEntity withdrawal) {
        return new WithdrawalView(withdrawal.getId(), withdrawal.getAmount(), withdrawal.getDate());
    }

    private static TimeDeposit toDomain(TimeDepositEntity entity) {
        return new TimeDeposit(
                entity.getId(),
                entity.getPlanType(),
                entity.getBalance().doubleValue(),
                entity.getOpenedDate(),
                entity.getLastInterestAppliedDate());
    }
}
