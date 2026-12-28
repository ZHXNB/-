package com.example.shop2.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * Mock AI 实现：不调用任何大模型，把 AiService 按检索结果拼好的确定性回答
 * 分片推送给前端（模拟流式打字），用于无 API Key 时演示完整链路与自动化测试。
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockAiProvider implements AiProvider {

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public void stream(StreamRequest req, Consumer<String> onDelta) throws Exception {
        String reply = req.mockReply() == null ? "" : req.mockReply();
        int i = 0;
        while (i < reply.length()) {
            int step = Math.min(3, reply.length() - i);
            onDelta.accept(reply.substring(i, i + step));
            i += step;
            Thread.sleep(12);
        }
    }
}
