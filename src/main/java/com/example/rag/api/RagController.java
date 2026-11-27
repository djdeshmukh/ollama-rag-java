package com.example.rag.api;

import com.example.rag.model.AskRequest;
import com.example.rag.model.AskResponse;
import com.example.rag.service.RagService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class RagController {
	private final RagService rag;

	public RagController(RagService rag) {
		this.rag = rag;
	}

	@PostMapping("/ask")
	public AskResponse ask(@RequestBody AskRequest request) {
		try {
			return rag.ask(request.question());
		} catch (IllegalArgumentException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		} catch (IllegalStateException e) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
		}
	}

	@PostMapping("/documents")
	public Map<String, Object> addDocument(@RequestBody Map<String, String> request) {
		String source = request.getOrDefault("source", "api-document");
		String text = request.get("text");
		try {
			return Map.of("source", source, "chunksAdded", rag.addDocument(source, text), "totalChunks",
					rag.indexedChunks());
		} catch (IllegalArgumentException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		} catch (IllegalStateException e) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
		}
	}

	@GetMapping("/health")
	public Map<String, Object> health() {
		return Map.of("status", "UP", "indexedChunks", rag.indexedChunks());
	}
}
