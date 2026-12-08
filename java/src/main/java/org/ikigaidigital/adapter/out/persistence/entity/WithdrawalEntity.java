package org.ikigaidigital.adapter.out.persistence.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "withdrawals")
public class WithdrawalEntity {
    @Id
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "timeDepositId", nullable = false,
            foreignKey = @ForeignKey(name = "fk_withdrawals_time_deposit"))
    private TimeDepositEntity timeDeposit;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate date;

    protected WithdrawalEntity() {
    }

    public WithdrawalEntity(Integer id, TimeDepositEntity timeDeposit, BigDecimal amount, LocalDate date) {
        this.id = id;
        this.timeDeposit = timeDeposit;
        this.amount = amount;
        this.date = date;
    }

    public Integer getId() {
        return id;
    }

    public TimeDepositEntity getTimeDeposit() {
        return timeDeposit;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }
}
