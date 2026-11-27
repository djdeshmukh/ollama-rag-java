
package com.example.rag.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class OllamaClient {

	private final RestClient restClient;

	private final String chatModel;
	private final String embeddingModel;

	public OllamaClient(@Value("${ollama.base-url}") String baseUrl, @Value("${ollama.chat-model}") String chatModel,
			@Value("${ollama.embedding-model}") String embeddingModel) {

		this.restClient = RestClient.builder().baseUrl(baseUrl).build();

		this.chatModel = chatModel;
		this.embeddingModel = embeddingModel;
	}

	// Generate embeddings
	public List<Double> embed(String text) {

		try {
			Map<String, Object> request = Map.of("model", embeddingModel, "prompt", text);

			JsonNode response = restClient.post().uri("/api/embeddings").contentType(MediaType.APPLICATION_JSON)
					.body(request).retrieve().body(JsonNode.class);

			JsonNode vector = response.path("embedding");

			if (!vector.isArray() || vector.isEmpty()) {
				throw new IllegalStateException("Ollama returned no embedding. Model: " + embeddingModel);
			}

			List<Double> result = new ArrayList<>();

			vector.forEach(value -> result.add(value.asDouble()));

			return result;

		} catch (Exception e) {
			throw new IllegalStateException("Could not create embedding: " + e.getMessage(), e);
		}
	}

	// Generate AI response
	public String generate(String prompt) {

		try {
			Map<String, Object> request = Map.of("model", chatModel, "prompt", prompt, "stream", false);

			JsonNode response = restClient.post().uri("/api/generate").contentType(MediaType.APPLICATION_JSON)
					.body(request).retrieve().body(JsonNode.class);

			String answer = response.path("response").asText();

			if (answer.isBlank()) {
				throw new IllegalStateException("Ollama returned an empty response. Model: " + chatModel);
			}

			return answer;

		} catch (Exception e) {
			throw new IllegalStateException("Could not generate answer: " + e.getMessage(), e);
		}
	}
}
