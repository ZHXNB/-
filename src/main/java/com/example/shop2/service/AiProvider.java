package com.example.shop2.service;

import java.util.List;
import java.util.function.Consumer;

/**
 * 大模型服务商抽象。
 *
 * 默认 {@link MockAiProvider}（不发起真实调用，基于检索结果模板化回答，便于离线演示/测试）。
 * 接入真实模型：使用 {@link OpenAiCompatProvider}（OpenAI 兼容协议，DeepSeek / 通义千问 / 豆包等均可），
 * 在 application.yml 将 app.ai.provider 改为 openai_compat 并填入 base-url / api-key / model 即可。
 */
public interface AiProvider {

    String name();

    /**
     * 流式生成回答：逐段回调 onDelta(text)。
     *
     * @param req messages 为完整对话（system + 历史 + 当前提问）；mockReply 为按检索结果拼好的确定性兜底回答（供 mock 使用）
     */
    void stream(StreamRequest req, Consumer<String> onDelta) throws Exception;

    record Message(String role, String content) {
    }

    record StreamRequest(List<Message> messages, String mockReply) {
    }
}
