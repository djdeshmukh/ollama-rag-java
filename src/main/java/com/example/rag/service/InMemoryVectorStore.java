package com.example.rag.service;

import com.example.rag.model.DocumentChunk;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Component
public class InMemoryVectorStore {
    private final List<DocumentChunk> chunks = new CopyOnWriteArrayList<>();

    public void add(String source, String text, List<Double> embedding) {
        chunks.add(new DocumentChunk(UUID.randomUUID().toString(), source, text, List.copyOf(embedding)));
    }

    public List<DocumentChunk> search(List<Double> query, int topK) {
        return chunks.stream()
                .map(c -> new Scored(c, cosine(query, c.embedding())))
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(topK)
                .map(Scored::chunk)
                .collect(Collectors.toList());
    }

    public int size() { return chunks.size(); }

    private double cosine(List<Double> a, List<Double> b) {
        if (a.size() != b.size()) return 0.0;
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return normA == 0 || normB == 0 ? 0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private record Scored(DocumentChunk chunk, double score) { }
}
