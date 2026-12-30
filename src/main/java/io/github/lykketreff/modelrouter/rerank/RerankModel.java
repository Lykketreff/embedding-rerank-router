package io.github.lykketreff.modelrouter.rerank;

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
     * <p>documents 的每一项都会原样序列化为 JSON。不同 Rerank 协议支持的元素类型不同：
     * 文本模型通常接受 {@code String}；OpenRouter 等多模态协议还可以接受
     * {@code {"text": "..."}}、{@code {"image": "..."}} 或同时包含两者的对象。
     *
     * @param query 查询文本
     * @param documents 候选文档
     * @param <D> 文档元素类型
     * @return 按相关性降序排列的结果，结果中的 document 保持原始类型
     */
    <D> Mono<List<RerankResult<D>>> rerank(String query, List<D> documents);

    /**
     * 对文档重排序。
     *
     * @param query 查询文本
     * @param documents 候选文档
     * @param topN 本次请求返回的结果数量；为空时使用配置的默认值，默认值也为空时由服务端决定
     * @param <D> 文档元素类型
     * @return 按相关性降序排列的结果，结果中的 document 保持原始类型
     */
    <D> Mono<List<RerankResult<D>>> rerank(String query, List<D> documents, Integer topN);

    /**
     * 模型名称，用于日志和标识。
     */
    String getModelName();
}
