package com.example.part6;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

public class Part6 {

    private static final String BOOK_FILE = "book/pride_and_prejudice.txt";
    
    private static final String COLLECTION = "gutenberg_part6";

    private static final String QDRANT_HTTP = "http://localhost:6333";
    private static final String OLLAMA_HTTP = "http://localhost:11434";
    private static final String EMBED_MODEL = "nomic-embed-text";

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsage();
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "ingest" -> ingestOnce();
            case "search" -> searchLoop();
            default -> printUsage();
        }
    }

    private static void printUsage() {
        System.out.println("""
                Part 6: Gutenberg -> Qdrant Vector DB (semantic search)

                Prereqs:
                  1) Qdrant running: docker run -p 6333:6333 qdrant/qdrant
                  2) Ollama running + model pulled: ollama pull nomic-embed-text

                Commands:
                  mvn -q exec:java -Dexec.args="ingest"
                  mvn -q exec:java -Dexec.args="search"
                """);
    }

    // ------------------- INGEST -------------------

    private static void ingestOnce() throws Exception {
        // Check if book file exists
        Path bookPath = Path.of(BOOK_FILE);
        if (!Files.exists(bookPath)) {
            System.err.println("ERROR: Book file not found: " + BOOK_FILE);
            System.err.println("Please place your Gutenberg .txt file in the 'book' folder.");
            return;
        }

        requireUp(QDRANT_HTTP + "/collections", "Qdrant");
        requireUp(OLLAMA_HTTP + "/api/tags", "Ollama");

        System.out.println("Reading book from: " + BOOK_FILE);
        String raw = Files.readString(bookPath, StandardCharsets.UTF_8);
        String text = stripGutenbergHeaderFooter(raw);
        System.out.println("Chars after stripping header/footer: " + text.length());

        System.out.println("Chunking...");
        List<String> chunks = chunkText(text, 900, 150);
        System.out.println("Total chunks: " + chunks.size());

        // Determine vector size dynamically from one embedding
        List<Double> firstVec = embed("hello");
        int vectorSize = firstVec.size();
        System.out.println("Embedding vector size: " + vectorSize);

        createCollectionIfMissing(vectorSize);

        System.out.println("Embedding + inserting into Qdrant (this can take a bit)...");
        int batchSize = 32;
        int inserted = 0;

        for (int i = 0; i < chunks.size(); i += batchSize) {
            List<String> batch = chunks.subList(i, Math.min(i + batchSize, chunks.size()));

            List<List<Double>> vectors = new ArrayList<>(batch.size());
            for (String c : batch) {
                vectors.add(embed(c));
            }

            upsertBatch(i, batch, vectors);
            inserted += batch.size();

            if (inserted % 256 == 0) {
                System.out.println("Inserted chunks: " + inserted);
            }
        }

        System.out.println("Ingest complete. Total inserted chunks: " + inserted);
        System.out.println("Now run: mvn -q exec:java -Dexec.args=\"search\"");
    }

    private static void createCollectionIfMissing(int vectorSize) throws Exception {
        HttpRequest get = HttpRequest.newBuilder()
                .uri(URI.create(QDRANT_HTTP + "/collections/" + COLLECTION))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();

        HttpResponse<String> resp = HTTP.send(get, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() == 200) {
            System.out.println("Collection exists: " + COLLECTION);
            return;
        }

        System.out.println("Creating collection: " + COLLECTION);

        String body = """
                {
                  "vectors": {
                    "size": %d,
                    "distance": "Cosine"
                  }
                }
                """.formatted(vectorSize);

        HttpRequest put = HttpRequest.newBuilder()
                .uri(URI.create(QDRANT_HTTP + "/collections/" + COLLECTION))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> putResp = HTTP.send(put, HttpResponse.BodyHandlers.ofString());
        if (putResp.statusCode() / 100 != 2) {
            throw new RuntimeException("Failed to create collection: " + putResp.statusCode() + " " + putResp.body());
        }

        System.out.println("Collection created.");
    }

    private static void upsertBatch(int startIndex, List<String> chunks, List<List<Double>> vectors) throws Exception {
        List<Map<String, Object>> points = new ArrayList<>(chunks.size());

        for (int j = 0; j < chunks.size(); j++) {
            int idx = startIndex + j;

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("chunk_index", idx);
            payload.put("text", chunks.get(j));

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("id", idx);
            point.put("vector", vectors.get(j));
            point.put("payload", payload);

            points.add(point);
        }

        Map<String, Object> req = new LinkedHashMap<>();
        req.put("points", points);

        String json = MAPPER.writeValueAsString(req);

        HttpRequest put = HttpRequest.newBuilder()
                .uri(URI.create(QDRANT_HTTP + "/collections/" + COLLECTION + "/points?wait=true"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> resp = HTTP.send(put, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) {
            throw new RuntimeException("Upsert failed: " + resp.statusCode() + " " + resp.body());
        }
    }

    // ------------------- SEARCH -------------------

    private static void searchLoop() throws Exception {
        requireUp(QDRANT_HTTP + "/collections", "Qdrant");
        requireUp(OLLAMA_HTTP + "/api/tags", "Ollama");

        System.out.println("Searching collection: " + COLLECTION);
        System.out.println("Type a query. Type 'exit' to quit.\n");

        try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
            while (true) {
                System.out.print("Query> ");
                String q = br.readLine();
                if (q == null) return;

                q = q.trim();
                if (q.equalsIgnoreCase("exit")) return;
                if (q.isBlank()) continue;

                List<Double> qVec = embed(q);
                List<SearchHit> hits = qdrantSearch(qVec, 5);

                System.out.println("\nTop matches:");
                for (int i = 0; i < hits.size(); i++) {
                    SearchHit h = hits.get(i);
                    System.out.println("\n#" + (i + 1) + " score=" + h.score);
                    System.out.println(trimForDisplay(h.text, 700));
                }
                System.out.println();
            }
        }
    }

    private static List<SearchHit> qdrantSearch(List<Double> queryVector, int topK) throws Exception {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("vector", queryVector);
        req.put("limit", topK);
        req.put("with_payload", true);

        String json = MAPPER.writeValueAsString(req);

        HttpRequest post = HttpRequest.newBuilder()
                .uri(URI.create(QDRANT_HTTP + "/collections/" + COLLECTION + "/points/search"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> resp = HTTP.send(post, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) {
            throw new RuntimeException("Search failed: " + resp.statusCode() + " " + resp.body());
        }

        JsonNode root = MAPPER.readTree(resp.body());
        JsonNode result = root.get("result");
        if (result == null || !result.isArray()) return List.of();

        List<SearchHit> hits = new ArrayList<>();
        for (JsonNode node : result) {
            double score = node.get("score").asDouble();
            JsonNode payload = node.get("payload");
            String text = (payload != null && payload.get("text") != null) ? payload.get("text").asText() : "";
            hits.add(new SearchHit(score, text));
        }
        return hits;
    }

    private record SearchHit(double score, String text) {}

    // ------------------- EMBEDDINGS (Ollama) -------------------

    private static List<Double> embed(String text) throws Exception {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("model", EMBED_MODEL);
        req.put("prompt", text);

        String json = MAPPER.writeValueAsString(req);

        HttpRequest post = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_HTTP + "/api/embeddings"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> resp = HTTP.send(post, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) {
            throw new RuntimeException("Ollama embeddings failed: " + resp.statusCode() + " " + resp.body());
        }

        JsonNode root = MAPPER.readTree(resp.body());
        JsonNode emb = root.get("embedding");
        if (emb == null || !emb.isArray()) {
            throw new RuntimeException("Unexpected embedding response: " + resp.body());
        }

        List<Double> vec = new ArrayList<>(emb.size());
        for (JsonNode v : emb) vec.add(v.asDouble());
        return vec;
    }

    // ------------------- HELPERS -------------------

    private static void requireUp(String url, String name) throws Exception {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) {
                throw new RuntimeException(name + " not reachable: " + url + " status=" + resp.statusCode());
            }
        } catch (Exception e) {
            throw new RuntimeException(name + " not running or not reachable at: " + url, e);
        }
    }

    private static String stripGutenbergHeaderFooter(String text) {
        String startMarker = "*** START OF THE PROJECT GUTENBERG EBOOK";
        String endMarker = "*** END OF THE PROJECT GUTENBERG EBOOK";

        int start = text.indexOf(startMarker);
        if (start != -1) {
            int nextLine = text.indexOf("\n", start);
            if (nextLine != -1) text = text.substring(nextLine);
        }

        int end = text.indexOf(endMarker);
        if (end != -1) {
            text = text.substring(0, end);
        }

        return text.trim();
    }

    private static List<String> chunkText(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            int end = Math.min(i + chunkSize, text.length());
            String chunk = text.substring(i, end).trim();
            if (!chunk.isBlank()) chunks.add(chunk);

            if (end == text.length()) break;
            i = Math.max(0, end - overlap);
        }
        return chunks;
    }

    private static String trimForDisplay(String s, int max) {
        s = s.replaceAll("\\s+", " ").trim();
        if (s.length() <= max) return s;
        return s.substring(0, max) + "...";
    }
}
