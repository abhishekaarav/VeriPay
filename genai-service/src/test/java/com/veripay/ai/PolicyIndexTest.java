package com.veripay.ai;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PolicyIndexTest {
    private final LocalEmbedding embeddings = new LocalEmbedding();
    private final PolicyCatalog catalog = new PolicyCatalog(new BigDecimal("5000.00"), ZoneId.of("Asia/Kolkata"), 300);

    @ParameterizedTest
    @CsvSource({
            "refund timeline, refunds",
            "paise kab wapas aayenge, refunds",
            "Roz ki limit kitni hai, daily-limit",
            "I forgot my MPIN, mpin-reset",
            "Fraud ki shikayat kaise karu, fraud-disputes",
            "bill ka hissa kaise baant sakte hain, bill-splits",
            "Auto pay reminder cancel karo, autopay",
            "How do I decline a collect request, collect"
    })
    void ranksBilingualQuestionsByCosine(String question, String expected) {
        var query = embeddings.embed(question);
        var closest = catalog.policies().stream()
                .max(Comparator.comparingDouble(policy -> cosine(query, embeddings.embed(policy.keywords()))))
                .orElseThrow();
        assertThat(closest.topic()).isEqualTo(expected);
        assertThat(cosine(query, embeddings.embed(closest.keywords()))).isGreaterThan(0.35);
    }

    @Test
    void serializesDeterministicPgvectorValuesAndRejectsIrrelevantQueries() {
        var vector = embeddings.embed("AUTO-PAY");
        assertThat(vector).hasSize(256).isEqualTo(embeddings.embed("auto pay"));
        String literal = LocalEmbedding.literal(vector);
        assertThat(literal).startsWith("[").endsWith("]");
        assertThat(literal.split(",")).hasSize(256);
        assertThat(embeddings.hasConcept(embeddings.embed("a totally unrelated question"))).isFalse();
    }

    @Test
    @SuppressWarnings("unchecked")
    void bindsVectorAndFormatsLocalizedRows() throws Exception {
        JdbcClient db = mock(JdbcClient.class);
        var statement = mock(JdbcClient.StatementSpec.class, RETURNS_SELF);
        var result = mock(JdbcClient.MappedQuerySpec.class);
        var mapping = ArgumentCaptor.forClass(RowMapper.class);
        when(db.sql(contains("1 - (embedding <=> CAST(:query AS public.vector))"))).thenReturn(statement);
        when(statement.query(mapping.capture())).thenReturn(result);
        when(result.list()).thenReturn(List.of());
        var vector = embeddings.embed("daily limit");
        new PolicyIndex(db, catalog, embeddings).search(vector, Language.HINGLISH);
        verify(statement).param("query", LocalEmbedding.literal(vector));
        var row = mock(ResultSet.class);
        when(row.getString("topic")).thenReturn("daily-limit");
        when(row.getString("hinglish")).thenReturn("Roz ki limit INR 5000 hai.");
        when(row.getDouble("similarity")).thenReturn(0.87);
        assertThat(mapping.getValue().mapRow(row, 0))
                .isEqualTo(new PolicyIndex.Source("daily-limit", "Roz ki limit INR 5000 hai.", 0.87));
    }

    private double cosine(float[] left, float[] right) {
        double dot = 0, a = 0, b = 0;
        for (int i = 0; i < left.length; i++) {
            dot += left[i] * right[i];
            a += left[i] * left[i];
            b += right[i] * right[i];
        }
        return dot / Math.sqrt(a * b);
    }
}
