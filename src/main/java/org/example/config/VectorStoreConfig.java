package org.example.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingClient;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Configuration
public class VectorStoreConfig {

    private static final int VECTOR_DIM = 1536;
    private static final Random random = new Random();

    // 生成一个随机的非零向量（每个分量在 -1 到 1 之间）
    private List<Double> randomVector() {
        return IntStream.range(0, VECTOR_DIM)
                .mapToObj(i -> random.nextDouble() * 2 - 1) // [-1, 1)
                .collect(Collectors.toList());
    }

    @Bean
    public EmbeddingClient embeddingClient() {
        return new EmbeddingClient() {
            @Override
            public List<Double> embed(String text) {
                // 返回随机向量，确保非零
                return randomVector();
            }

            @Override
            public List<Double> embed(Document document) {
                return embed(document.getContent());
            }

            @Override
            public List<List<Double>> embed(List<String> texts) {
                return texts.stream().map(this::embed).collect(Collectors.toList());
            }

            @Override
            public EmbeddingResponse call(EmbeddingRequest request) {
                List<String> texts = request.getInstructions();
                List<List<Double>> embeddings = embed(texts);
                List<Embedding> embeddingData = new ArrayList<>();
                for (int i = 0; i < embeddings.size(); i++) {
                    embeddingData.add(new Embedding(embeddings.get(i), i));
                }
                return new EmbeddingResponse(embeddingData);
            }
        };
    }

    @Bean
    public VectorStore vectorStore(EmbeddingClient embeddingClient) {
        return new SimpleVectorStore(embeddingClient);
    }
}