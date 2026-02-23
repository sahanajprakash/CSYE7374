package com.example.part5;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.List;

@SpringBootApplication
public class Part5DemoApplication implements CommandLineRunner {

    private final ChatModel chatModel;
    private final EmbeddingModel embeddingModel;

    public Part5DemoApplication(ChatModel chatModel, EmbeddingModel embeddingModel) {
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
    }

    public static void main(String[] args) {
        SpringApplication.run(Part5DemoApplication.class, args);
    }

    @Override
    public void run(String... args) {
        runChatModelDemo();
        runEmbeddingModelDemo();
    }

    private void runChatModelDemo() {
        System.out.println("\n=== ChatModel demo ===");

        var template = new PromptTemplate("Explain Kubernetes in 2 sentences for a beginner.");
        Prompt prompt = template.create();

        var response = chatModel.call(prompt);
        System.out.println(response.getResult().getOutput().getText());
    }

    private void runEmbeddingModelDemo() {
        System.out.println("\n=== EmbeddingModel demo ===");

        List<String> texts = List.of(
                "Kubernetes helps run containers.",
                "Pasta is quick to cook."
        );

        EmbeddingResponse resp = embeddingModel.call(new EmbeddingRequest(texts, null));

        // Print embedding sizes
        for (int i = 0; i < texts.size(); i++) {
            float[] vec = resp.getResults().get(i).getOutput();
            System.out.println("Text: " + texts.get(i));
            System.out.println("Embedding length: " + vec.length);
        }

        // Optional: cosine similarity between the two embeddings
        float[] a = resp.getResults().get(0).getOutput();
        float[] b = resp.getResults().get(1).getOutput();
        System.out.println("Cosine similarity: " + cosineSimilarity(a, b));
    }

    private static double cosineSimilarity(float[] a, float[] b) {
        double dot = 0.0, na = 0.0, nb = 0.0;
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) {
            dot += (double) a[i] * b[i];
            na += (double) a[i] * a[i];
            nb += (double) b[i] * b[i];
        }
        if (na == 0.0 || nb == 0.0) return 0.0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }
}
