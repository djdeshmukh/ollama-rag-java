package com.example.rag.service;

import com.example.rag.model.AskResponse;
import com.example.rag.model.DocumentChunk;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class RagService {
	private final OllamaClient ollama;
	private final InMemoryVectorStore store;
	@Value("${rag.top-k:3}")
	private int topK;

	public RagService(OllamaClient ollama, InMemoryVectorStore store) {
		this.ollama = ollama;
		this.store = store;
	}

	@PostConstruct
	public void loadSampleKnowledge() {
		try {
			String text = new String(new ClassPathResource("knowledge.txt").getInputStream().readAllBytes(),
					StandardCharsets.UTF_8);
			addDocument("knowledge.txt", text);
		} catch (Exception e) {
			throw new IllegalStateException("Unable to load sample knowledge base", e);
		}
	}

	public int addDocument(String source, String text) {
		if (text == null || text.isBlank())
			throw new IllegalArgumentException("Document text must not be empty");
		List<String> chunks = split(text, 700, 100);
		for (String chunk : chunks)
			store.add(source, chunk, ollama.embed(chunk));
		return chunks.size();
	}

	public AskResponse ask(String question) {
		if (question == null || question.isBlank())
			throw new IllegalArgumentException("Question must not be empty");
		List<DocumentChunk> matches = store.search(ollama.embed(question), topK);
		if (matches.isEmpty())
			return new AskResponse("No documents are indexed yet.", List.of());
		StringBuilder context = new StringBuilder();
		for (DocumentChunk chunk : matches)
			context.append("[Source: ").append(chunk.source()).append("]\n").append(chunk.text()).append("\n\n");
		String prompt = "You are a helpful assistant. Answer the question using only the context below. "
				+ "If the context does not contain the answer, say you don't know based on the indexed documents. "
				+ "Do not invent facts.\n\nCONTEXT:\n" + context + "\nQUESTION: " + question + "\nANSWER:";
		List<String> sources = matches.stream().map(DocumentChunk::source).distinct().toList();
		return new AskResponse(ollama.generate(prompt), sources);
	}

	public int indexedChunks() {
		return store.size();
	}

	private List<String> split(String text, int maxChars, int overlap) {
		List<String> chunks = new ArrayList<>();
		String normalized = text.replaceAll("\\s+", " ").trim();
		int start = 0;
		while (start < normalized.length()) {
			int end = Math.min(start + maxChars, normalized.length());
			if (end < normalized.length()) {
				int boundary = normalized.lastIndexOf(' ', end);
				if (boundary > start + maxChars / 2)
					end = boundary;
			}
			chunks.add(normalized.substring(start, end).trim());
			if (end == normalized.length())
				break;
			start = Math.max(start + 1, end - overlap);
		}
		return chunks;
	}
}
