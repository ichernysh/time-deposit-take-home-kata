package org.ikigaidigital.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "timeDeposits", indexes = {
        @Index(name = "idx_time_deposits_opened_date_id", columnList = "openedDate, id")
})
public class TimeDepositEntity {
    @Id
    private Integer id;

    @Column(nullable = false)
    private String planType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false)
    private LocalDate openedDate;

    private LocalDate lastInterestAppliedDate;

    protected TimeDepositEntity() {
    }

    public TimeDepositEntity(Integer id, String planType, BigDecimal balance, LocalDate openedDate,
                             LocalDate lastInterestAppliedDate) {
        this.id = id;
        this.planType = planType;
        this.balance = balance;
        this.openedDate = openedDate;
        this.lastInterestAppliedDate = lastInterestAppliedDate;
    }

    public Integer getId() {
        return id;
    }

    public String getPlanType() {
        return planType;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public LocalDate getOpenedDate() {
        return openedDate;
    }

    public LocalDate getLastInterestAppliedDate() {
        return lastInterestAppliedDate;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public void setLastInterestAppliedDate(LocalDate lastInterestAppliedDate) {
        this.lastInterestAppliedDate = lastInterestAppliedDate;
    }
}
