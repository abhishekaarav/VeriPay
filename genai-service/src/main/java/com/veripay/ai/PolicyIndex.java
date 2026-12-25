package com.veripay.ai;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class PolicyIndex implements ApplicationRunner {
    record Source(String topic, String snippet, double similarity) {}

    private final JdbcClient db;
    private final PolicyCatalog catalog;
    private final LocalEmbedding embeddings;

    PolicyIndex(JdbcClient db, PolicyCatalog catalog, LocalEmbedding embeddings) {
        this.db = db;
        this.catalog = catalog;
        this.embeddings = embeddings;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        for (var policy : catalog.policies()) {
            String vector = LocalEmbedding.literal(embeddings.embed(policy.keywords()));
            db.sql("""
                    INSERT INTO genai.policy_chunks(topic,english,hinglish,embedding)
                    VALUES (?,?,?,CAST(? AS public.vector))
                    ON CONFLICT (topic) DO UPDATE SET english=excluded.english,
                        hinglish=excluded.hinglish, embedding=excluded.embedding
                    """).params(policy.topic(), policy.english(), policy.hinglish(), vector).update();
        }
    }

    List<Source> search(float[] vector, Language language) {
        return db.sql("""
                SELECT topic, english, hinglish, 1 - (embedding <=> CAST(:query AS public.vector)) AS similarity
                FROM genai.policy_chunks
                WHERE 1 - (embedding <=> CAST(:query AS public.vector)) >= 0.35
                ORDER BY similarity DESC, topic LIMIT 3
                """).param("query", LocalEmbedding.literal(vector))
                .query((row, number) -> new Source(row.getString("topic"),
                        language.text(row.getString("english"), row.getString("hinglish")),
                        row.getDouble("similarity"))).list();
    }
}
