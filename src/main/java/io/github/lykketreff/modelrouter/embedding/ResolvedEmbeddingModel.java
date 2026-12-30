package io.github.lykketreff.modelrouter.embedding;

/**
 * 厂商级与模型级配置合并后的最终 Embedding 参数。
 */
record ResolvedEmbeddingModel(
        String provider,
        String modelKey,
        String protocol,
        String apiKey,
        String baseUrl,
        String modelName,
        Integer dimensions) {
}
