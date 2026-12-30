package io.github.lykketreff.modelrouter.rerank;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 内置 Rerank 协议及默认连接信息。
 */
enum RerankProtocol {

    COHERE("cohere", "https://api.cohere.com", "/v2/rerank", false),
    JINA("jina", "https://api.jina.ai", "/v1/rerank", false),
    DASHSCOPE(
            "dashscope",
            "https://dashscope.aliyuncs.com",
            "/api/v1/services/rerank/text-rerank/text-rerank",
            true),
    OPENROUTER("openrouter", "https://openrouter.ai", "/api/v1/rerank", false);

    private final String id;
    private final String defaultBaseUrl;
    private final String defaultEndpointPath;
    private final boolean dashScopeRequestFormat;

    RerankProtocol(String id,
                   String defaultBaseUrl,
                   String defaultEndpointPath,
                   boolean dashScopeRequestFormat) {
        this.id = id;
        this.defaultBaseUrl = defaultBaseUrl;
        this.defaultEndpointPath = defaultEndpointPath;
        this.dashScopeRequestFormat = dashScopeRequestFormat;
    }

    String id() {
        return id;
    }

    String defaultBaseUrl() {
        return defaultBaseUrl;
    }

    String defaultEndpointPath() {
        return defaultEndpointPath;
    }

    boolean dashScopeRequestFormat() {
        return dashScopeRequestFormat;
    }

    static RerankProtocol from(String protocol) {
        String normalized = protocol == null
                ? ""
                : protocol.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        for (RerankProtocol candidate : values()) {
            if (candidate.id.equals(normalized)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("不支持的 Rerank protocol: " + protocol
                + "，支持的 protocol: "
                + Arrays.stream(values()).map(RerankProtocol::id).collect(Collectors.joining(", ")));
    }
}
