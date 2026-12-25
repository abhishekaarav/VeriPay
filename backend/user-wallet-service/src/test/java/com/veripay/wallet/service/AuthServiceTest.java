package com.veripay.wallet.service;

import com.veripay.wallet.dto.AuthDto.Login;
import com.veripay.wallet.dto.AuthDto.Register;
import com.veripay.wallet.dto.AuthDto.Tokens;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.Role;
import com.veripay.wallet.model.User;
import com.veripay.wallet.model.Vpa;
import com.veripay.wallet.model.Wallet;
import com.veripay.wallet.repository.UserRepository;
import com.veripay.wallet.repository.WalletRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock WalletRepository wallets;
    @Mock TokenService tokens;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final String password = "only-for-testing";
    private final UUID id = UUID.randomUUID();
    private AuthService auth;

    @BeforeEach
    void setUp() {
        auth = new AuthService(users, wallets, encoder, tokens);
    }

    @Test
    void registrationCreatesOnlyAUserAndZeroBalanceWallet() {
        var saved = mock(User.class);
        when(saved.id()).thenReturn(id);
        when(users.save(any())).thenReturn(saved);
        var result = auth.register(new Register("Jane Doe", "Jane@Example.com", password, null));
        var user = ArgumentCaptor.forClass(User.class);
        var wallet = ArgumentCaptor.forClass(Wallet.class);
        verify(users).existsByEmail("jane@example.com");
        verify(users).save(user.capture());
        verify(wallets).saveAndFlush(wallet.capture());
        assertThat(encoder.matches(password, user.getValue().passwordHash())).isTrue();
        assertThat(user.getValue().role()).isEqualTo(Role.ROLE_USER);
        assertThat(result.userId()).isEqualTo(id);
        assertThat(result.vpa()).startsWith("janedoe").matches(Vpa.PATTERN);
        assertThat(wallet.getValue().vpa()).isEqualTo(result.vpa());
        assertThat(wallet.getValue().balance()).isZero();
    }

    @Test
    void duplicateVpaPreventsSavingUser() {
        when(wallets.existsByVpa("jane@veripay")).thenReturn(true);
        assertThatThrownBy(() -> auth.register(new Register("Jane", "j@example.com", password, "jane@veripay")))
                .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.status()).isEqualTo(HttpStatus.CONFLICT));
        verify(users, never()).save(any());
    }

    @Test
    void loginIssuesPairOnlyAfterPasswordCheck() {
        var user = new User("Jane", "j@example.com", encoder.encode(password));
        when(users.findByEmail("j@example.com")).thenReturn(Optional.of(user));
        var pair = new Tokens("access", "refresh", 900);
        when(tokens.issue(user)).thenReturn(pair);
        assertThatThrownBy(() -> auth.login(new Login("j@example.com", "incorrect")))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> auth.login(new Login("unknown@example.com", password)))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(tokens);
        assertThat(auth.login(new Login("J@example.com", password))).isEqualTo(pair);
    }

    @Test
    void refreshReadsCurrentRoleAndIssuesNewPair() {
        User user = new User("Jane", "j@example.com", "hash");
        when(tokens.consume("old")).thenReturn(id);
        when(users.findById(id)).thenReturn(Optional.of(user));
        when(tokens.issue(user)).thenReturn(new Tokens("new", "rotated", 900));
        assertThat(auth.refresh("old").refreshToken()).isEqualTo("rotated");
    }

    @Test
    void googleLoginDoesNotLinkAccountsByEmail() {
        var account = new GoogleIdentity.Account("subject", "existing@example.test", "Existing");
        when(users.existsByEmail(account.email())).thenReturn(true);
        assertThatThrownBy(() -> auth.google(account)).isInstanceOf(ApiException.class);
        verifyNoInteractions(tokens);
        verify(users, never()).save(any());
    }

    @Test
    void googleLoginUsesVerifiedSubjectAndRejectsDisabledProvider() {
        assertThatThrownBy(() -> new GoogleIdentity("").verify("untrusted")).isInstanceOf(ApiException.class);
        var account = new GoogleIdentity.Account("subject", "email@example.test", "User");
        var user = mock(User.class);
        when(users.findByGoogleSubject("subject")).thenReturn(Optional.of(user));
        auth.google(account);
        verify(tokens).issue(user);
        verifyNoInteractions(wallets);
    }

    @Test
    void generatedVpasAreDistinctAndValidForNonAsciiNames() {
        assertThat(Vpa.generate("नाम")).matches(Vpa.PATTERN).isNotEqualTo(Vpa.generate("नाम"));
        assertThat(Vpa.generate("a".repeat(80))).matches(Vpa.PATTERN);
        assertThat("bad name@veripay").doesNotMatch(Vpa.PATTERN);
    }
}
