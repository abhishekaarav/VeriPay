package com.veripay.wallet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;

@Entity
@Table(name = "users")
class User {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 60)
    private String passwordHash;

    @Column(length = 60)
    private String mpinHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Role role;

    @Version
    private long version;

    protected User() {}

    User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = Role.ROLE_USER;
    }

    UUID id() {
        return id;
    }

    Role role() {
        return role;
    }

    String passwordHash() {
        return passwordHash;
    }

    String mpinHash() {
        return mpinHash;
    }

    void setMpinHash(String mpinHash) {
        this.mpinHash = mpinHash;
    }
}
