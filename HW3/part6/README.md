# Part 6: Gutenberg eBook Semantic Search with Qdrant Vector DB

This Java program reads an eBook from Project Gutenberg, stores it in a Qdrant Vector Database, and allows semantic search queries over the book content.

## Overview

- **Ingest**: Downloads/reads a Gutenberg eBook, chunks the text, generates embeddings using Ollama, and stores vectors in Qdrant
- **Search**: Takes user queries, embeds them, and finds semantically similar passages from the book

## Prerequisites

### 1. Docker
Install Docker Desktop from [docker.com](https://www.docker.com/products/docker-desktop/)

### 2. Ollama
Install Ollama from [ollama.ai](https://ollama.ai/) and pull the embedding model:
```bash
ollama pull nomic-embed-text
```

### 3. Java 17+
Ensure Java 17 or higher is installed:
```bash
java -version
```

### 4. Maven
Maven is required to build and run the project.

## Setup

### Step 1: Start Qdrant
```bash
docker run -p 6333:6333 -p 6334:6334 \
  -v ~/qdrant_storage:/qdrant/storage \
  qdrant/qdrant
```
Leave this terminal running.

### Step 2: Verify Services
```bash
# Check Qdrant
curl http://localhost:6333/collections

# Check Ollama
curl http://localhost:11434/api/tags
```

### Step 3: Add Your Book
1. Go to [gutenberg.org](https://www.gutenberg.org/)
2. Download any book as **Plain Text UTF-8** (.txt)
3. Place it in the `book/` folder
4. Update `BOOK_FILE` in `Part6.java` if using a different filename

## Running the Program

### Ingest (Run Once)
This reads the book, chunks it, embeds each chunk, and stores in Qdrant:
```bash
cd HW3/part6
mvn clean compile exec:java -Dexec.args="ingest"
```

Expected output:
```
Reading book from: book/pride_and_prejudice.txt
Chars after stripping header/footer: 743241
Chunking...
Total chunks: 991
Embedding vector size: 768
Creating collection: gutenberg_part6
Collection created.
Embedding + inserting into Qdrant (this can take a bit)...
Inserted chunks: 256
Inserted chunks: 512
Inserted chunks: 768
Ingest complete. Total inserted chunks: 991
```

### Search (Interactive)
Query the book content semantically:
```bash
mvn exec:java -Dexec.args="search"
```

Example session:
```
Searching collection: gutenberg_part6
Type a query. Type 'exit' to quit.

Query> love and marriage
Top matches:

#1 score=0.789
"It is a truth universally acknowledged, that a single man in possession..."

Query> Mr. Darcy's pride
...

Query> exit
```

## Project Structure

```
part6/
├── pom.xml                          # Maven configuration
├── README.md                        # This file
├── book/
│   └── pride_and_prejudice.txt      # Your Gutenberg eBook
└── src/main/java/com/example/part6/
    └── Part6.java                   # Main program
```

## How It Works

1. **Text Chunking**: The book is split into ~900 character chunks with 150 character overlap for context continuity

2. **Embedding**: Each chunk is converted to a 768-dimensional vector using Ollama's `nomic-embed-text` model

3. **Vector Storage**: Vectors are stored in Qdrant with the original text as payload

4. **Semantic Search**: User queries are embedded and compared against stored vectors using cosine similarity

## Configuration

Edit these constants in `Part6.java` to customize:

| Constant | Description | Default |
|----------|-------------|---------|
| `BOOK_FILE` | Path to your Gutenberg book | `book/pride_and_prejudice.txt` |
| `COLLECTION` | Qdrant collection name | `gutenberg_part6` |
| `EMBED_MODEL` | Ollama embedding model | `nomic-embed-text` |
| `QDRANT_HTTP` | Qdrant server URL | `http://localhost:6333` |
| `OLLAMA_HTTP` | Ollama server URL | `http://localhost:11434` |

## Troubleshooting

### "Qdrant not running"
Start Qdrant with Docker:
```bash
docker run -p 6333:6333 qdrant/qdrant
```

### "Ollama not running"
Start Ollama and ensure the model is pulled:
```bash
ollama serve
ollama pull nomic-embed-text
```

### "Book file not found"
Ensure your `.txt` file is in the `book/` folder and the filename matches `BOOK_FILE` in the code.

### "ClassNotFoundException"
Ensure the package declaration is `package com.example.part6;` (not `main.java.com.example.part6`)

## Dependencies

- **Jackson Databind**: JSON parsing for API communication
- **Java HTTP Client**: Built-in HTTP client for REST API calls

