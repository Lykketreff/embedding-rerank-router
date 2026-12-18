package io.github.loongmain.modelrouter.embedding;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Embedding 模型路由配置。
 *
 * <pre>
 * model-router:
 *   embedding:
 *     default-provider: dashscope
 *     providers:
 *       dashscope:
 *         protocol: dashscope
 *         api-key: ${DASHSCOPE_API_KEY}
 *         default-model: text
 *         models:
 *           text:
 *             model-name: text-embedding-v3
 *             dimensions: 1024
 * </pre>
 *
 * <p>支持的 protocol：
 * <ul>
 *   <li>{@code openai}：AgentScope {@code OpenAITextEmbedding}</li>
 *   <li>{@code dashscope}：AgentScope {@code DashScopeTextEmbedding}</li>
 *   <li>{@code dashscope-multimodal}：AgentScope {@code DashScopeMultiModalEmbedding}</li>
 *   <li>{@code ollama}：AgentScope {@code OllamaTextEmbedding}</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "loongmain.model-router.embedding", ignoreUnknownFields = false)
public class EmbeddingRouterProperties {

    /**
     * 默认厂商 key；为空时使用 providers 中的第一个厂商。
     */
    private String defaultProvider;

    /**
     * 厂商表：key 为业务侧使用的厂商标识。
     */
    private Map<String, ProviderConfig> providers = new LinkedHashMap<>();

    public String getDefaultProvider() {
        return defaultProvider;
    }

    public void setDefaultProvider(String defaultProvider) {
        this.defaultProvider = defaultProvider;
    }

    public Map<String, ProviderConfig> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, ProviderConfig> providers) {
        this.providers = providers == null ? new LinkedHashMap<>() : providers;
    }

    /**
     * 一个 Embedding 厂商的连接配置和模型列表。
     */
    public static class ProviderConfig {

        /**
         * 底层 AgentScope Embedding Provider，例如 openai、dashscope、dashscope-multimodal、ollama。
         * 为空时使用厂商 key 本身。
         */
        private String protocol;

        /**
         * 厂商 Base URL；为空时使用 AgentScope 对应 Provider 的默认值。
         */
        private String baseUrl;

        /**
         * API Key；OpenAI、DashScope 必填，Ollama 可省略。
         */
        private String apiKey;

        /**
         * 厂商级默认向量维度；模型级 dimensions 可覆盖。
         */
        private Integer dimensions;

        /**
         * 该厂商默认使用的模型别名；为空时使用第一个模型。
         */
        private String defaultModel;

        /**
         * 模型表：key 为业务侧使用的模型别名。
         */
        private Map<String, ModelConfig> models = new LinkedHashMap<>();

        public String getProtocol() {
            return protocol;
        }

        public void setProtocol(String protocol) {
            this.protocol = protocol;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public Integer getDimensions() {
            return dimensions;
        }

        public void setDimensions(Integer dimensions) {
            this.dimensions = dimensions;
        }

        public String getDefaultModel() {
            return defaultModel;
        }

        public void setDefaultModel(String defaultModel) {
            this.defaultModel = defaultModel;
        }

        public Map<String, ModelConfig> getModels() {
            return models;
        }

        public void setModels(Map<String, ModelConfig> models) {
            this.models = models == null ? new LinkedHashMap<>() : models;
        }
    }

    /**
     * 单个 Embedding 模型配置。
     */
    public static class ModelConfig {

        /**
         * 服务端真实模型名，例如 text-embedding-3-small、text-embedding-v3、nomic-embed-text。
         */
        private String modelName;

        /**
         * 模型级协议覆盖；为空时使用厂商级 protocol。
         */
        private String protocol;

        /**
         * 模型级向量维度覆盖；为空时使用厂商级 dimensions。
         */
        private Integer dimensions;

        public String getModelName() {
            return modelName;
        }

        public void setModelName(String modelName) {
            this.modelName = modelName;
        }

        public String getProtocol() {
            return protocol;
        }

        public void setProtocol(String protocol) {
            this.protocol = protocol;
        }

        public Integer getDimensions() {
            return dimensions;
        }

        public void setDimensions(Integer dimensions) {
            this.dimensions = dimensions;
        }
    }
}
