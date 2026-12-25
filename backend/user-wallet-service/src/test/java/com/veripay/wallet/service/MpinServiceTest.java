package com.veripay.wallet.service;

import com.veripay.wallet.dto.VerificationDto;
import com.veripay.wallet.exception.ApiException;
import com.veripay.wallet.model.User;
import com.veripay.wallet.repository.UserRepository;
import jakarta.validation.Validation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MpinServiceTest {
    @Mock UserRepository users;
    @Mock OtpService otp;
    @Mock StringRedisTemplate redis;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UUID id = UUID.randomUUID();
    private final UUID verificationId = UUID.randomUUID();
    private final User user = new User("Jane", "j@example.com", "hash");

    @Test
    void pinIsHashedAndCorrectAttemptResetsLimit() {
        var service = new MpinService(users, otp, encoder, redis);
        when(users.findById(id)).thenReturn(Optional.of(user));
        when(redis.execute(org.mockito.ArgumentMatchers.<RedisScript<Long>>any(), anyList())).thenReturn(1L, 2L);
        service.set(id, verificationId, "0007");
        verify(otp).consume(id, verificationId);
        assertThat(user.mpinHash()).isNotEqualTo("0007");
        assertThat(encoder.matches("0007", user.mpinHash())).isTrue();
        assertThatThrownBy(() -> service.verify(id, "9999")).isInstanceOf(ApiException.class);
        service.verify(id, "0007");
        verify(redis).delete("veripay:mpin-attempts:" + id);
    }

    @Test
    void exhaustedLimitBlocksEvenACorrectPin() {
        var service = new MpinService(users, otp, encoder, redis);
        user.setMpinHash(encoder.encode("0007"));
        when(users.findById(id)).thenReturn(Optional.of(user));
        when(redis.execute(org.mockito.ArgumentMatchers.<RedisScript<Long>>any(), anyList())).thenReturn(6L);
        assertThatThrownBy(() -> service.verify(id, "0007")).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.status()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void setupRequiresFreshOtp() {
        var service = new MpinService(users, otp, encoder, redis);
        doThrow(ApiException.invalidOtp()).when(otp).consume(id, verificationId);
        assertThatThrownBy(() -> service.set(id, verificationId, "1234")).isInstanceOf(ApiException.class);
        verifyNoInteractions(users);
    }

    @Test
    void validationAcceptsExactlyFourDigits() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (String invalid : List.of("123", "12345", "a123", " 123")) {
                assertThat(validator.validate(new VerificationDto.SetMpin(verificationId, invalid))).isNotEmpty();
            }
            assertThat(validator.validate(new VerificationDto.Mpin("0001"))).isEmpty();
        }
    }
}
