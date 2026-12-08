package org.ikigaidigital.persistence.repository;

import org.ikigaidigital.persistence.entity.WithdrawalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WithdrawalRepository extends JpaRepository<WithdrawalEntity, Integer> {
    List<WithdrawalEntity> findByTimeDeposit_IdIn(List<Integer> timeDepositIds);
}
