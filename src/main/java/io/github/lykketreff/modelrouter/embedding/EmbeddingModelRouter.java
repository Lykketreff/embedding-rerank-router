package io.github.lykketreff.modelrouter.embedding;

import io.agentscope.core.embedding.EmbeddingModel;

import java.util.Set;

/**
 * Embedding 模型路由入口。
 *
 * <p>返回值直接使用 AgentScope Java 2.0 的 {@link EmbeddingModel}，业务方可以将其交给
 * AgentScope 的 {@code SimpleKnowledge} 等 RAG 组件。厂商、协议、Base URL、API Key、
 * 模型名和向量维度均来自 {@code loongmain.model-router.embedding.*} 配置。
 */
public interface EmbeddingModelRouter {

    /**
     * 使用当前激活厂商的默认模型。
     */
    EmbeddingModel getModel();

    /**
     * 使用指定厂商的默认模型。
     */
    EmbeddingModel getModel(String provider);

    /**
     * 使用指定厂商和模型别名对应的 AgentScope {@link EmbeddingModel}。
     */
    EmbeddingModel getModel(String provider, String modelKey);

    /**
     * 已配置的厂商 key。
     */
    Set<String> providers();

    /**
     * 指定厂商下已配置的模型别名。
     */
    Set<String> modelKeys(String provider);

    /**
     * 指定厂商的默认模型别名。
     */
    String defaultModelKeyOf(String provider);

    /**
     * 运行时切换当前激活厂商。
     */
    void switchProvider(String provider);

    /**
     * 当前激活厂商；未配置任何厂商时返回 {@code null}。
     */
    String currentProvider();
}
