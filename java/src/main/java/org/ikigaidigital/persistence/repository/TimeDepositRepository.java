package org.ikigaidigital.persistence.repository;

import org.ikigaidigital.persistence.entity.TimeDepositEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimeDepositRepository extends JpaRepository<TimeDepositEntity, Integer> {
    List<TimeDepositEntity> findByIdGreaterThanOrderByIdAsc(Integer id, Pageable pageable);

    @Query("""
            SELECT deposit
            FROM TimeDepositEntity deposit
            WHERE deposit.openedDate < :eligibilityCutoff
                AND (deposit.lastInterestAppliedDate IS NULL
                    OR deposit.lastInterestAppliedDate < :interestPeriodStart)
            ORDER BY deposit.openedDate ASC, deposit.id ASC
            """)
    List<TimeDepositEntity> findFirstEligibleBalanceUpdatePage(
            @Param("eligibilityCutoff") LocalDate eligibilityCutoff,
            @Param("interestPeriodStart") LocalDate interestPeriodStart,
            Pageable pageable);

    @Query("""
            SELECT deposit
            FROM TimeDepositEntity deposit
            WHERE deposit.openedDate < :eligibilityCutoff
                AND (deposit.lastInterestAppliedDate IS NULL
                    OR deposit.lastInterestAppliedDate < :interestPeriodStart)
                AND (
                    deposit.openedDate > :afterOpenedDate
                    OR (deposit.openedDate = :afterOpenedDate AND deposit.id > :afterId)
                )
            ORDER BY deposit.openedDate ASC, deposit.id ASC
            """)
    List<TimeDepositEntity> findNextEligibleBalanceUpdatePage(
            @Param("eligibilityCutoff") LocalDate eligibilityCutoff,
            @Param("interestPeriodStart") LocalDate interestPeriodStart,
            @Param("afterOpenedDate") LocalDate afterOpenedDate,
            @Param("afterId") Integer afterId,
            Pageable pageable);

    Optional<TimeDepositEntity> findFirstByOrderByIdDesc();

    Optional<TimeDepositEntity> findFirstByOrderByIdAsc();
}
