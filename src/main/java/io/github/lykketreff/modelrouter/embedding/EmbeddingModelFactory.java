package io.github.lykketreff.modelrouter.embedding;

import io.agentscope.core.embedding.EmbeddingModel;
import io.agentscope.core.embedding.dashscope.DashScopeMultiModalEmbedding;
import io.agentscope.core.embedding.dashscope.DashScopeTextEmbedding;
import io.agentscope.core.embedding.ollama.OllamaTextEmbedding;
import io.agentscope.core.embedding.openai.OpenAITextEmbedding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

/**
 * 使用 AgentScope Java 2.0.5 自带的 Embedding 实现创建模型。
 *
 * <p>这里不自行实现 Embedding HTTP 协议，只负责把厂商配置映射到 AgentScope 的
 * {@code OpenAITextEmbedding}、{@code DashScopeTextEmbedding}、
 * {@code DashScopeMultiModalEmbedding} 和 {@code OllamaTextEmbedding}。
 */
final class EmbeddingModelFactory {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingModelFactory.class);
    private static final List<String> SUPPORTED_PROTOCOLS = List.of(
            "openai",
            "dashscope",
            "dashscope-multimodal",
            "ollama");

    EmbeddingModel create(ResolvedEmbeddingModel model) {
        String protocol = normalizeProtocol(model.protocol());
        if (!SUPPORTED_PROTOCOLS.contains(protocol)) {
            throw new IllegalArgumentException(
                    "不支持的 Embedding protocol: " + model.protocol()
                            + "，支持的 protocol: " + SUPPORTED_PROTOCOLS);
        }

        try {
            EmbeddingModel embeddingModel = switch (protocol) {
                case "openai" -> buildOpenAI(model);
                case "dashscope" -> buildDashScope(model);
                case "dashscope-multimodal" -> buildDashScopeMultimodal(model);
                case "ollama" -> buildOllama(model);
                default -> throw new IllegalStateException("Unreachable Embedding protocol: " + protocol);
            };
            log.debug("Created embedding model {}/{} -> protocol={}, model={}, baseUrl={}",
                    model.provider(), model.modelKey(), protocol, model.modelName(), model.baseUrl());
            return embeddingModel;
        } catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "无法创建 Embedding 模型 " + model.provider() + "/" + model.modelKey()
                            + " (protocol=" + protocol + ", model=" + model.modelName()
                            + ")。请检查 api-key、base-url、dimensions 配置: " + ex.getMessage(),
                    ex);
        }
    }

    private static EmbeddingModel buildOpenAI(ResolvedEmbeddingModel model) {
        OpenAITextEmbedding.Builder builder = OpenAITextEmbedding.builder()
                .apiKey(model.apiKey())
                .modelName(model.modelName());
        if (hasText(model.baseUrl())) {
            builder.baseUrl(model.baseUrl());
        }
        if (model.dimensions() != null) {
            builder.dimensions(model.dimensions());
        }
        return builder.build();
    }

    private static EmbeddingModel buildDashScope(ResolvedEmbeddingModel model) {
        DashScopeTextEmbedding.Builder builder = DashScopeTextEmbedding.builder()
                .apiKey(model.apiKey())
                .modelName(model.modelName());
        if (hasText(model.baseUrl())) {
            builder.baseUrl(model.baseUrl());
        }
        if (model.dimensions() != null) {
            builder.dimensions(model.dimensions());
        }
        return builder.build();
    }

    private static EmbeddingModel buildDashScopeMultimodal(ResolvedEmbeddingModel model) {
        DashScopeMultiModalEmbedding.Builder builder = DashScopeMultiModalEmbedding.builder()
                .apiKey(model.apiKey())
                .modelName(model.modelName());
        if (hasText(model.baseUrl())) {
            builder.baseUrl(model.baseUrl());
        }
        if (model.dimensions() != null) {
            builder.dimensions(model.dimensions());
        }
        return builder.build();
    }

    private static EmbeddingModel buildOllama(ResolvedEmbeddingModel model) {
        OllamaTextEmbedding.Builder builder = OllamaTextEmbedding.builder()
                .modelName(model.modelName());
        if (hasText(model.baseUrl())) {
            builder.baseUrl(model.baseUrl());
        }
        if (model.dimensions() != null) {
            builder.dimensions(model.dimensions());
        }
        return builder.build();
    }

    private static String normalizeProtocol(String protocol) {
        return protocol == null
                ? ""
                : protocol.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
