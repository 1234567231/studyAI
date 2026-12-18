package com.kaoyan.study.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 模型配置。Key 只从服务端环境变量注入（AI_API_KEY），绝不入库、不进前端、不打日志。
 * 默认 DeepSeek（OpenAI 兼容格式），换任何兼容厂商只需改环境变量。
 */
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {
    private String apiKey = "";
    private String baseUrl = "https://api.deepseek.com";
    private String model = "deepseek-flash";
    private int timeoutSeconds = 60;
    private boolean thinkingDisabled = true;

    public boolean configured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    public boolean isThinkingDisabled() { return thinkingDisabled; }
    public void setThinkingDisabled(boolean thinkingDisabled) { this.thinkingDisabled = thinkingDisabled; }
}
