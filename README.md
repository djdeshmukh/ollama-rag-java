# Simple Java RAG Application using Ollama

A minimal Retrieval-Augmented Generation (RAG) application built with Java 17, Spring Boot, Ollama, and an in-memory vector store.

## Requirements

- Java 17 or newer
- Maven 3.8+
- Ollama installed and running
- Models downloaded locally:

```bash
ollama pull llama3.2:3b
ollama pull nomic-embed-text
```

Ollama normally listens on `http://localhost:11434`.

## Run

From the project root:

```bash
mvn clean package
mvn spring-boot:run
```

Or run the packaged jar:

```bash
java -jar target/ollama-rag-java-1.0.0.jar
```

The sample `knowledge.txt` is embedded and indexed at application startup. First startup requires Ollama to be running and both models available. Model inference can take time depending on your computer.

## Ask a question

```bash
curl -X POST http://localhost:8080/api/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What is RAG and how does this demo use it?"}'
```

Example response:

```json
{
  "answer": "RAG combines retrieval with generation...",
  "sources": ["knowledge.txt"]
}
```

## Add a document

Send plain text as JSON. The document is split into overlapping chunks, embedded by Ollama, and stored in memory.

```bash
curl -X POST http://localhost:8080/api/documents \
  -H "Content-Type: application/json" \
  -d '{"source":"team-notes.txt","text":"The claims service validates policy status before processing a claim."}'
```

Then ask:

```bash
curl -X POST http://localhost:8080/api/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What does the claims service check?"}'
```

## Health check

```bash
curl http://localhost:8080/api/health
```

## Configuration

Edit `src/main/resources/application.properties`:

```properties
server.port=8080
ollama.base-url=http://localhost:11434
ollama.chat-model=llama3.2:3b
ollama.embedding-model=nomic-embed-text
rag.top-k=3
```

## How the RAG flow works

1. At startup, the sample knowledge file is split into chunks.
2. Ollama creates an embedding for each chunk using `nomic-embed-text`.
3. The in-memory store retains each chunk and vector.
4. On a question, Ollama embeds the question.
5. The app retrieves the top-k chunks by cosine similarity.
6. The retrieved context and question are sent to `llama3.2:3b` for an answer.

## Important limitations

- The vector store is intentionally in memory; indexed content is lost when the app stops.
- This is a learning/demo project, not production-hardened.
- Ollama and the models are separate local prerequisites and are not bundled in the ZIP.
- The build requires Maven to download Spring Boot dependencies from Maven Central.
