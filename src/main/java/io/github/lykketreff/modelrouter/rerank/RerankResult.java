package io.github.lykketreff.modelrouter.rerank;

import java.util.Objects;

/**
 * 一条重排序结果。
 *
 * @param index 文档在原始输入列表中的下标
 * @param document 原始文档输入，类型与请求中的 documents 元素一致
 * @param relevanceScore 相关性得分
 * @param <D> 文档元素类型，通常是 String，也可以是 Map 或自定义对象
 */
public record RerankResult<D>(int index, D document, double relevanceScore) {

    public RerankResult {
        if (index < 0) {
            throw new IllegalArgumentException("index 不能小于 0");
        }
        Objects.requireNonNull(document, "document");
        if (!Double.isFinite(relevanceScore)) {
            throw new IllegalArgumentException("relevanceScore 必须是有限数值");
        }
    }
}
