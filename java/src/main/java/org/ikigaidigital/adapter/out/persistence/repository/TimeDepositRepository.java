package org.ikigaidigital.adapter.out.persistence.repository;

import org.ikigaidigital.adapter.out.persistence.entity.TimeDepositEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TimeDepositRepository extends JpaRepository<TimeDepositEntity, Integer> {
    List<TimeDepositEntity> findByIdGreaterThanOrderByIdAsc(Integer id, Pageable pageable);

    Optional<TimeDepositEntity> findFirstByOrderByIdAsc();
}
