package com.veripay.wallet.model;

import com.veripay.wallet.repository.WalletRepository;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(showSql = false, properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class WalletOptimisticLockTest {
    @Autowired EntityManagerFactory factory;
    @Autowired WalletRepository wallets;

    @Test
    void secondWriterCannotOverwriteFirstCommittedBalance() {
        UUID userId = UUID.randomUUID();
        wallets.saveAndFlush(new Wallet(userId, "two@veripay"));
        try (var first = factory.createEntityManager(); var second = factory.createEntityManager()) {
            first.getTransaction().begin();
            second.getTransaction().begin();
            try {
                String query = "select w from Wallet w where w.userId = :id";
                var a = first.createQuery(query, Wallet.class).setParameter("id", userId).getSingleResult();
                var b = second.createQuery(query, Wallet.class).setParameter("id", userId).getSingleResult();
                a.credit(new BigDecimal("50.00"));
                first.getTransaction().commit();
                b.credit(new BigDecimal("10.00"));
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
            } finally {
                if (first.getTransaction().isActive()) {
                    first.getTransaction().rollback();
                }
                if (second.getTransaction().isActive()) {
                    second.getTransaction().rollback();
                }
            }
        }
        assertThat(wallets.findByUserId(userId).orElseThrow().balance()).isEqualByComparingTo("50.00");
    }
}
