package io.github.loongmain.modelrouter.rerank;

import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 重排序模型。
 *
 * <p>AgentScope Java 2.0.5 没有提供独立的 Rerank 模型接口。本接口按照 AgentScope
 * {@code EmbeddingModel} 的响应式风格定义，并由本 Starter 的 HTTP 实现复用 AgentScope 的
 * {@code HttpTransport} 与 {@code JsonUtils}。
 */
public interface RerankModel {

    /**
     * 使用模型配置的默认 topN 对文档重排序。
     *
     * @param query 查询文本
     * @param documents 候选文档
     * @return 按相关性降序排列的结果
     */
    Mono<List<RerankResult>> rerank(String query, List<String> documents);

    /**
     * 对文档重排序。
     *
     * @param query 查询文本
     * @param documents 候选文档
     * @param topN 本次请求返回的结果数量；为空时使用配置的默认值，默认值也为空时由服务端决定
     * @return 按相关性降序排列的结果
     */
    Mono<List<RerankResult>> rerank(String query, List<String> documents, Integer topN);

    /**
     * 模型名称，用于日志和标识。
     */
    String getModelName();
}
