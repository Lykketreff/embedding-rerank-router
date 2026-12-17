package io.github.loongmain.modelrouter.rerank;

import java.util.Objects;

/**
 * 一条重排序结果。
 *
 * @param index 文档在原始输入列表中的下标
 * @param document 原始文档文本
 * @param relevanceScore 相关性得分
 */
public record RerankResult(int index, String document, double relevanceScore) {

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
