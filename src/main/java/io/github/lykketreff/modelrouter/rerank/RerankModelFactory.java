package io.github.lykketreff.modelrouter.rerank;

import io.agentscope.core.model.transport.HttpTransport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * 根据合并后的配置创建 {@link RerankModel}。
 *
 * <p>实际 HTTP 调用复用 AgentScope 的 {@link HttpTransport}，默认使用
 * {@code HttpTransportFactory.getDefault()}，也可以通过 Spring Bean 覆盖。
 */
final class RerankModelFactory {

    private static final Logger log = LoggerFactory.getLogger(RerankModelFactory.class);

    private final HttpTransport transport;

    RerankModelFactory(HttpTransport transport) {
        this.transport = Objects.requireNonNull(transport, "transport");
    }

    RerankModel create(ResolvedRerankModel model) {
        RerankProtocol protocol = RerankProtocol.from(model.protocol());
        Integer topN = model.topN();
        if (topN != null && topN <= 0) {
            throw new IllegalArgumentException(
                    "Rerank 模型 " + model.provider() + "/" + model.modelKey()
                            + " 的 top-n 必须大于 0，实际值: " + topN);
        }

        String baseUrl = firstNonBlank(model.baseUrl(), protocol.defaultBaseUrl());
        String endpointPath = firstNonBlank(
                model.endpointPath(), protocol.defaultEndpointPath());
        String url = joinUrl(baseUrl, endpointPath);

        log.debug("Created rerank model {}/{} -> protocol={}, model={}, url={}, topN={}",
                model.provider(), model.modelKey(), protocol.id(), model.modelName(), url, topN);
        return new HttpRerankModel(
                protocol,
                url,
                model.apiKey(),
                model.provider(),
                model.modelKey(),
                model.modelName(),
                topN,
                transport);
    }

    private static String joinUrl(String baseUrl, String endpointPath) {
        String base = baseUrl;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String path = endpointPath.startsWith("/") ? endpointPath : "/" + endpointPath;
        return base + path;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
