package com.example.shop2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 问答配置（application.yml 的 app.ai）
 */
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    /** mock | openai_compat */
    private String provider = "mock";
    /** mock 时为展示名；openai_compat 时为请求体的 model（如 deepseek-flash / qwen-plus） */
    private String model = "shop2-demo";
    /** OpenAI 兼容 base url（含 /v1） */
    private String baseUrl = "https://api.deepseek.com/v1";
    private String apiKey = "";
    private double temperature = 0.4;
    private int maxTokens = 512;
    /** 带入 prompt 的历史轮数（1 轮 = user + assistant） */
    private int historyTurns = 6;
    /** 每用户每日提问次数上限 */
    private int dailyLimit = 20;
    private int maxInputChars = 500;
    /** 注入 prompt 的候选商品数量上限 */
    private int topProducts = 6;

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
    public int getHistoryTurns() { return historyTurns; }
    public void setHistoryTurns(int historyTurns) { this.historyTurns = historyTurns; }
    public int getDailyLimit() { return dailyLimit; }
    public void setDailyLimit(int dailyLimit) { this.dailyLimit = dailyLimit; }
    public int getMaxInputChars() { return maxInputChars; }
    public void setMaxInputChars(int maxInputChars) { this.maxInputChars = maxInputChars; }
    public int getTopProducts() { return topProducts; }
    public void setTopProducts(int topProducts) { this.topProducts = topProducts; }
}
