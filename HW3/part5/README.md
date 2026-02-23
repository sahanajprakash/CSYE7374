# Part 5: Spring AI - ChatModel & EmbeddingModel Demo

This Spring Boot application demonstrates two Spring AI interfaces:
- **ChatModel** - For conversational AI interactions
- **EmbeddingModel** - For generating text embeddings

## Overview

The program runs two demos on startup:
1. **ChatModel Demo**: Uses Ollama to explain Kubernetes in 2 sentences
2. **EmbeddingModel Demo**: Embeds two sentences and calculates their cosine similarity

## Prerequisites

### 1. Ollama
Install Ollama from [ollama.ai](https://ollama.ai/) and pull the required model:
```bash
ollama pull llama3.2
```

### 2. Java 17+
Ensure Java 17 or higher is installed:
```bash
java -version
```

## Configuration

The application is configured in `src/main/resources/application.properties`:
```properties
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.model=llama3.2
spring.ai.ollama.embedding.model=llama3.2
```

## Running the Application

From the `part5` directory:
```bash
./mvnw spring-boot:run
```

Or with Maven:
```bash
mvn spring-boot:run
```

## Expected Output

```
=== ChatModel demo ===
Kubernetes is an open-source platform that automates the deployment, scaling, 
and management of containerized applications. It helps developers run their 
applications consistently across different environments.

=== EmbeddingModel demo ===
Text: Kubernetes helps run containers.
Embedding length: 768
Text: Pasta is quick to cook.
Embedding length: 768
Cosine similarity: 0.234567
```

## Project Structure

```
part5/
├── pom.xml                              # Maven dependencies (Spring AI)
├── src/main/java/com/example/part5/
│   └── Part5DemoApplication.java        # Main application
└── src/main/resources/
    └── application.properties           # Ollama configuration
```

## Spring AI Interfaces Demonstrated

| Interface | Description | Method Used |
|-----------|-------------|-------------|
| `ChatModel` | Conversational AI | `chatModel.call(prompt)` |
| `EmbeddingModel` | Text embeddings | `embeddingModel.call(request)` |

## Dependencies

- Spring Boot 3.x
- Spring AI Ollama Starter
- Ollama (local LLM server)

## Author

CSYE7374 - Part 5 Programming Assignment
