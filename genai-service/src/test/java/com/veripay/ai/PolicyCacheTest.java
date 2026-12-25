package com.veripay.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyCacheTest {
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> values;
    @Mock PolicyIndex index;
    @Mock PolicyWriter writer;
    private final ObjectMapper mapper = new ObjectMapper();
    private final List<PolicyIndex.Source> sources = List.of(new PolicyIndex.Source("refunds", "Refund policy", 0.9));
    private final Duration ttl = Duration.ofMinutes(6);
    private PolicyService policies;

    @BeforeEach
    void setUp() {
        var catalog = new PolicyCatalog(BigDecimal.TEN, ZoneId.of("UTC"), 300);
        var options = new LlmOptions(LlmOptions.Provider.LOCAL, "local", "", "", "", "");
        policies = new PolicyService(index, new LocalEmbedding(), writer, redis, mapper, catalog, options, ttl);
    }

    @Test
    void hitSkipsDatabaseAndSynthesis() throws Exception {
        var cached = new PolicyService.Answer("Cached text", sources);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(startsWith("veripay:faq:"))).thenReturn(mapper.writeValueAsString(cached));
        assertThat(policies.answer("refunds", Language.ENGLISH)).isEqualTo(cached);
        verifyNoInteractions(index, writer);
    }

    @Test
    void missStoresOnlyPolicyContentWithExpiry() {
        when(redis.opsForValue()).thenReturn(values);
        when(index.search(any(), eq(Language.ENGLISH))).thenReturn(sources);
        when(writer.write(sources, Language.ENGLISH)).thenReturn("Refund policy");
        var answer = policies.answer("my refund for personal-reference", Language.ENGLISH);
        assertThat(answer.sources()).isEqualTo(sources);
        var key = ArgumentCaptor.forClass(String.class);
        var payload = ArgumentCaptor.forClass(String.class);
        verify(values).set(key.capture(), payload.capture(), eq(ttl));
        assertThat(key.getValue()).contains(":ENGLISH:").doesNotContain("personal-reference");
        assertThat(payload.getValue()).contains("Refund policy").doesNotContain("personal-reference", "wallet", "token");
    }

    @Test
    void cacheOutageStillReturnsGroundedAnswer() {
        when(redis.opsForValue()).thenThrow(new RedisConnectionFailureException("offline"));
        when(index.search(any(), eq(Language.ENGLISH))).thenReturn(sources);
        when(writer.write(sources, Language.ENGLISH)).thenReturn("Local answer");
        assertThat(policies.answer("refund", Language.ENGLISH).text()).isEqualTo("Local answer");
    }

    @Test
    void unrelatedQueriesDoNotPerformVectorSearchOrCachePersonalContent() {
        assertThat(policies.answer("show wallet balance", Language.ENGLISH).sources()).isEmpty();
        verifyNoInteractions(redis, index, writer);
    }
}
