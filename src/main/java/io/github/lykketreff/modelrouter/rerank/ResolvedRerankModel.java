package io.github.lykketreff.modelrouter.rerank;

/**
 * 厂商级与模型级配置合并后的最终 Rerank 参数。
 */
record ResolvedRerankModel(
        String provider,
        String modelKey,
        String protocol,
        String apiKey,
        String baseUrl,
        String endpointPath,
        String modelName,
        Integer topN) {
}
