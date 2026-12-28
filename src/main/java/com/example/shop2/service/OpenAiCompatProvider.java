package com.example.shop2.service;

import com.example.shop2.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * OpenAI 兼容协议（/chat/completions, stream=true）的流式客户端。
 * 可用于 DeepSeek / 通义千问(百炼兼容模式) / 豆包(方舟兼容模式) 等，改 base-url + model 即可切换。
 * 启用方式：application.yml 里 app.ai.provider: openai_compat，并配置 api-key。
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "openai_compat")
public class OpenAiCompatProvider implements AiProvider {

    private final AiProperties props;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public OpenAiCompatProvider(AiProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "openai_compat";
    }

    @Override
    public void stream(StreamRequest req, Consumer<String> onDelta) throws Exception {
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new IllegalStateException("未配置 app.ai.api-key，无法调用真实模型");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getModel());
        body.put("stream", true);
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        body.put("messages", req.messages().stream()
                .map(m -> {
                    Map<String, Object> mm = new LinkedHashMap<>();
                    mm.put("role", m.role());
                    mm.put("content", m.content());
                    return mm;
                })
                .toList());

        String url = props.getBaseUrl().replaceAll("/+$", "") + "/chat/completions";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + props.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();

        HttpResponse<Stream<String>> resp = http.send(request, HttpResponse.BodyHandlers.ofLines());
        if (resp.statusCode() != 200) {
            String err;
            try (Stream<String> s = resp.body()) {
                err = s.limit(10).collect(Collectors.joining("\n"));
            }
            throw new IllegalStateException("大模型返回 " + resp.statusCode() + ": " + truncate(err, 300));
        }

        try (Stream<String> lines = resp.body()) {
            lines.forEach(line -> {
                String s = line.trim();
                if (!s.startsWith("data:")) {
                    return;
                }
                String payload = s.substring(5).trim();
                if (payload.isEmpty() || "[DONE]".equals(payload)) {
                    return;
                }
                try {
                    JsonNode node = mapper.readTree(payload);
                    JsonNode choices = node.path("choices");
                    if (choices.isArray() && choices.size() > 0) {
                        JsonNode content = choices.get(0).path("delta").path("content");
                        if (!content.isMissingNode() && !content.isNull()) {
                            String text = content.asText();
                            if (!text.isEmpty()) {
                                onDelta.accept(text);
                            }
                        }
                    }
                } catch (Exception ignore) {
                    // 忽略无法解析的心跳/非 JSON 行
                }
            });
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
