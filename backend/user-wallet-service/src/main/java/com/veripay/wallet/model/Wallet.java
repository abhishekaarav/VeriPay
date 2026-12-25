package com.veripay.wallet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "wallets")
public class Wallet {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false, unique = true, length = 40)
    private String vpa;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO.setScale(2);

    @Version
    private long version;

    protected Wallet() {}

    public Wallet(UUID userId, String vpa) {
        this.userId = userId;
        this.vpa = vpa;
    }

    public void credit(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) {
            throw new IllegalArgumentException("Invalid credit amount");
        }
        balance = balance.add(amount);
    }

    public String vpa() {
        return vpa;
    }

    public BigDecimal balance() {
        return balance;
    }
}
