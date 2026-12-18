package io.github.loongmain.modelrouter.rerank;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rerank 模型路由配置。
 *
 * <pre>
 * model-router:
 *   rerank:
 *     default-provider: jina
 *     providers:
 *       jina:
 *         protocol: jina
 *         api-key: ${JINA_API_KEY}
 *         default-model: rerank
 *         models:
 *           rerank:
 *             model-name: jina-reranker-v2-base-multilingual
 *             top-n: 5
 * </pre>
 *
 * <p>支持的 protocol：
 * <ul>
 *   <li>{@code cohere}：Cohere v2 及 Cohere 兼容的重排序接口</li>
 *   <li>{@code jina}：Jina Reranker API</li>
 *   <li>{@code dashscope}：DashScope 原生文本重排序接口</li>
 *   <li>{@code openrouter}：OpenRouter 重排序接口，支持文本和多模态文档对象</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "loongmain.model-router.rerank", ignoreUnknownFields = false)
public class RerankRouterProperties {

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
     * 一个 Rerank 厂商的连接配置和模型列表。
     */
    public static class ProviderConfig {

        /**
         * 底层 Rerank 协议，例如 cohere、jina、dashscope、openrouter；为空时使用厂商 key 本身。
         */
        private String protocol;

        /**
         * 厂商 Base URL；为空时使用协议默认值。
         */
        private String baseUrl;

        /**
         * API Key；为空时不发送 Authorization 头。
         */
        private String apiKey;

        /**
         * 厂商级端点路径；模型级 endpoint-path 可覆盖。
         */
        private String endpointPath;

        /**
         * 厂商级默认 topN；模型级 top-n 可覆盖。
         */
        private Integer topN;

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

        public String getEndpointPath() {
            return endpointPath;
        }

        public void setEndpointPath(String endpointPath) {
            this.endpointPath = endpointPath;
        }

        public Integer getTopN() {
            return topN;
        }

        public void setTopN(Integer topN) {
            this.topN = topN;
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
     * 单个 Rerank 模型配置。
     */
    public static class ModelConfig {

        /**
         * 服务端真实模型名，例如 rerank-v3.5、jina-reranker-v2-base-multilingual、gte-rerank-v2。
         */
        private String modelName;

        /**
         * 模型级协议覆盖；为空时使用厂商级 protocol。
         */
        private String protocol;

        /**
         * 模型级端点路径覆盖；为空时使用厂商级 endpoint-path 或协议默认路径。
         */
        private String endpointPath;

        /**
         * 模型级 topN 覆盖；为空时使用厂商级 top-n。
         */
        private Integer topN;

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

        public String getEndpointPath() {
            return endpointPath;
        }

        public void setEndpointPath(String endpointPath) {
            this.endpointPath = endpointPath;
        }

        public Integer getTopN() {
            return topN;
        }

        public void setTopN(Integer topN) {
            this.topN = topN;
        }
    }
}
