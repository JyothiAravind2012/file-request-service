package com.example.filerequest.document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
/** Calls any OpenAI-compatible /embeddings endpoint (OpenAI, Ollama, LM Studio, vLLM...). */
@Component
public class EmbeddingClient {
    private static final int BATCH = 32;
    private final RestClient http;
    private final String model;
    private final int dimensions;
    public EmbeddingClient(@Value("${embedding.base-url:}") String baseUrl,
                           @Value("${embedding.api-key:}") String apiKey,
                           @Value("${embedding.model:}") String model,
                           @Value("${embedding.dimensions:768}") int dimensions) {
        this.model = model;
        this.dimensions = dimensions;
        if (baseUrl.isBlank()) {
            this.http = null;
        } else {
            RestClient.Builder b = RestClient.builder().baseUrl(baseUrl)
                    .requestFactory(factory());
            if (!apiKey.isBlank()) b.defaultHeader("Authorization", "Bearer " + apiKey);
            this.http = b.build();
        }
    }
    private static JdkClientHttpRequestFactory factory() {
        HttpClient c = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(c);
        f.setReadTimeout(Duration.ofSeconds(120));
        return f;
    }
    public boolean enabled() { return http != null; }
    public int dimensions() { return dimensions; }
    public List<float[]> embed(List<String> inputs) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i += BATCH) {
            out.addAll(embedBatch(inputs.subList(i, Math.min(i + BATCH, inputs.size()))));
        }
        return out;
    }
    @SuppressWarnings("unchecked")
    private List<float[]> embedBatch(List<String> batch) {
        Map<String, Object> res;
        try {
            res = http.post().uri("/embeddings").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("model", model, "input", batch))
                    .retrieve().body(Map.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Embedding service failed: " + e.getMessage());
        }
        List<Map<String, Object>> data = res == null ? null : (List<Map<String, Object>>) res.get("data");
        if (data == null || data.size() != batch.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Embedding service returned an unexpected response");
        }
        List<float[]> out = new ArrayList<>();
        for (Map<String, Object> d : data) {
            List<Number> v = (List<Number>) d.get("embedding");
            if (v == null || v.size() != dimensions) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Embedding has " + (v == null ? 0 : v.size()) + " dimensions, expected " + dimensions
                                + " (check embedding.dimensions)");
            }
            float[] f = new float[v.size()];
            for (int i = 0; i < f.length; i++) f[i] = v.get(i).floatValue();
            out.add(f);
        }
        return out;
    }
}
