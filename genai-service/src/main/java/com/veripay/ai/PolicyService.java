package com.veripay.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
class PolicyService {
    record Answer(String text, List<PolicyIndex.Source> sources) {}

    private static final Logger LOG = LoggerFactory.getLogger(PolicyService.class);
    private final PolicyIndex index;
    private final LocalEmbedding embeddings;
    private final PolicyWriter writer;
    private final StringRedisTemplate cache;
    private final ObjectMapper mapper;
    private final Duration ttl;
    private final String namespace;

    PolicyService(PolicyIndex index, LocalEmbedding embeddings, PolicyWriter writer, StringRedisTemplate cache,
                  ObjectMapper mapper, PolicyCatalog catalog, LlmOptions options, @Value("${veripay.cache-ttl}") Duration ttl) {
        if (!ttl.isPositive()) {
            throw new IllegalArgumentException("GENAI_CACHE_TTL_SECONDS must be positive");
        }
        this.index = index;
        this.embeddings = embeddings;
        this.writer = writer;
        this.cache = cache;
        this.mapper = mapper;
        this.ttl = ttl;
        namespace = "veripay:faq:v1:" + digest(catalog.policies().toString() + options.provider() + options.model());
    }

    Answer answer(String question, Language language) {
        float[] vector = embeddings.embed(question);
        if (!embeddings.hasConcept(vector)) {
            return new Answer("", List.of());
        }
        String key = namespace + ":" + language + ":" + digest(LocalEmbedding.literal(vector));
        try {
            String cached = cache.opsForValue().get(key);
            if (cached != null) {
                return mapper.readValue(cached, Answer.class);
            }
        } catch (DataAccessException | JsonProcessingException error) {
            LOG.warn("FAQ cache read unavailable. Retrieving policies from PostgreSQL.");
        }
        var sources = index.search(vector, language);
        if (sources.isEmpty()) {
            return new Answer("", List.of());
        }
        var answer = new Answer(writer.write(sources, language), sources);
        try {
            cache.opsForValue().set(key, mapper.writeValueAsString(answer), ttl);
        } catch (DataAccessException | JsonProcessingException error) {
            LOG.warn("FAQ cache write unavailable.");
        }
        return answer;
    }

    private static String digest(String input) {
        try {
            var bytes = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
