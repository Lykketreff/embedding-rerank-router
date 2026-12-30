package io.github.lykketreff.modelrouter.rerank;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.agentscope.core.model.transport.HttpRequest;
import io.agentscope.core.model.transport.HttpResponse;
import io.agentscope.core.model.transport.HttpTransport;
import io.agentscope.core.util.JsonCodec;
import io.agentscope.core.util.JsonUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 通过 AgentScope {@link HttpTransport} 调用 Rerank HTTP API 的实现。
 *
 * <p>请求体构造与响应解析支持 Cohere 兼容格式、OpenRouter 格式和 DashScope 原生格式。
 * 底层 HTTP 客户端、超时、JSON 编解码分别复用 AgentScope 的 {@code HttpTransport} 与
 * {@code JsonUtils}。documents 会按原类型序列化，因此既可以传文本字符串，也可以传 OpenRouter
 * 多模态文档对象。
 */
final class HttpRerankModel implements RerankModel {

    private static final Logger log = LoggerFactory.getLogger(HttpRerankModel.class);
    private static final int MAX_ERROR_BODY_LENGTH = 1000;

    private final RerankProtocol protocol;
    private final String url;
    private final String apiKey;
    private final String provider;
    private final String modelKey;
    private final String modelName;
    private final Integer defaultTopN;
    private final HttpTransport transport;

    HttpRerankModel(RerankProtocol protocol,
                    String url,
                    String apiKey,
                    String provider,
                    String modelKey,
                    String modelName,
                    Integer defaultTopN,
                    HttpTransport transport) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.url = Objects.requireNonNull(url, "url");
        this.apiKey = apiKey;
        this.provider = Objects.requireNonNull(provider, "provider");
        this.modelKey = Objects.requireNonNull(modelKey, "modelKey");
        this.modelName = Objects.requireNonNull(modelName, "modelName");
        this.defaultTopN = defaultTopN;
        this.transport = Objects.requireNonNull(transport, "transport");
    }

    @Override
    public <D> Mono<List<RerankResult<D>>> rerank(String query, List<D> documents) {
        return rerank(query, documents, null);
    }

    @Override
    public <D> Mono<List<RerankResult<D>>> rerank(String query,
                                                 List<D> documents,
                                                 Integer topN) {
        return Mono.defer(() -> {
            if (query == null || query.isBlank()) {
                return Mono.error(new RerankException(
                        "Rerank 请求的 query 不能为空，模型: " + provider + "/" + modelKey));
            }
            if (documents == null) {
                return Mono.error(new RerankException(
                        "Rerank 请求的 documents 不能为 null，模型: " + provider + "/" + modelKey));
            }
            if (documents.isEmpty()) {
                return Mono.just(List.of());
            }
            if (documents.stream().anyMatch(Objects::isNull)) {
                return Mono.error(new RerankException(
                        "Rerank 请求的 documents 不能包含 null，模型: " + provider + "/" + modelKey));
            }

            Integer effectiveTopN = topN != null ? topN : defaultTopN;
            if (effectiveTopN != null && effectiveTopN <= 0) {
                return Mono.error(new RerankException(
                        "Rerank topN 必须大于 0，模型: " + provider + "/" + modelKey
                                + "，实际值: " + effectiveTopN));
            }
            List<D> inputDocuments = List.copyOf(documents);
            Integer requestTopN = effectiveTopN;

            return Mono.fromCallable(() -> doRerank(query, inputDocuments, requestTopN))
                    .subscribeOn(Schedulers.boundedElastic());
        });
    }

    @Override
    public String getModelName() {
        return modelName;
    }

    private <D> List<RerankResult<D>> doRerank(String query,
                                               List<D> documents,
                                               Integer topN) {
        try {
            JsonCodec codec = JsonUtils.getJsonCodec();
            String requestBody = codec.toJson(buildRequestBody(query, documents, topN));
            HttpRequest.Builder requestBuilder = HttpRequest.builder()
                    .url(url)
                    .method("POST")
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .body(requestBody);
            if (apiKey != null && !apiKey.isBlank()) {
                requestBuilder.header("Authorization", "Bearer " + apiKey.trim());
            }

            log.debug("Calling rerank model {}/{}: protocol={}, url={}, topN={}",
                    provider, modelKey, protocol.id(), url, topN);
            HttpResponse response = transport.execute(requestBuilder.build());
            if (response == null) {
                throw new RerankException("Rerank 服务返回了空响应，模型: "
                        + provider + "/" + modelKey);
            }
            if (!response.isSuccessful()) {
                throw new RerankException("Rerank 请求失败: provider=" + provider
                        + ", model=" + modelKey
                        + ", status=" + response.getStatusCode()
                        + ", url=" + url
                        + ", body=" + abbreviate(response.getBody()));
            }
            return parseResponse(codec, response.getBody(), documents);
        } catch (RerankException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new RerankException("Rerank 调用失败: provider=" + provider
                    + ", model=" + modelKey + ", url=" + url + ": " + ex.getMessage(), ex);
        }
    }

    private Map<String, Object> buildRequestBody(String query,
                                                 List<?> documents,
                                                 Integer topN) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", modelName);

        if (protocol.dashScopeRequestFormat()) {
            Map<String, Object> input = new LinkedHashMap<>();
            input.put("query", query);
            input.put("documents", documents);

            Map<String, Object> parameters = new LinkedHashMap<>();
            if (topN != null) {
                parameters.put("top_n", topN);
            }
            parameters.put("return_documents", false);

            body.put("input", input);
            body.put("parameters", parameters);
        } else {
            body.put("query", query);
            body.put("documents", documents);
            if (topN != null) {
                body.put("top_n", topN);
            }
            body.put("return_documents", false);
        }
        return body;
    }

    private <D> List<RerankResult<D>> parseResponse(JsonCodec codec,
                                                    String responseBody,
                                                    List<D> documents) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new RerankException("Rerank 服务返回了空响应体，模型: "
                    + provider + "/" + modelKey);
        }

        List<Score> scores;
        if (protocol.dashScopeRequestFormat()) {
            DashScopeRerankResponse response =
                    codec.fromJson(responseBody, DashScopeRerankResponse.class);
            if (response == null || response.output() == null) {
                throw new RerankException("Rerank 响应缺少 output，模型: "
                        + provider + "/" + modelKey);
            }
            scores = response.output().results();
        } else {
            FlatRerankResponse response = codec.fromJson(responseBody, FlatRerankResponse.class);
            scores = response == null ? null : response.results();
        }

        if (scores == null) {
            throw new RerankException("Rerank 响应缺少 results，模型: "
                    + provider + "/" + modelKey);
        }

        List<RerankResult<D>> results = new ArrayList<>(scores.size());
        for (Score score : scores) {
            if (score == null || score.index() == null) {
                throw new RerankException("Rerank 响应存在缺少 index 的结果，模型: "
                        + provider + "/" + modelKey);
            }
            int index = score.index();
            if (index < 0 || index >= documents.size()) {
                throw new RerankException("Rerank 响应 index 越界: " + index
                        + "，documents 数量: " + documents.size()
                        + "，模型: " + provider + "/" + modelKey);
            }
            if (score.relevanceScore() == null || !Double.isFinite(score.relevanceScore())) {
                throw new RerankException("Rerank 响应缺少有效的 relevance_score，模型: "
                        + provider + "/" + modelKey);
            }
            results.add(new RerankResult<>(index, documents.get(index), score.relevanceScore()));
        }
        return List.copyOf(results);
    }

    private static String abbreviate(String value) {
        if (value == null) {
            return "<empty>";
        }
        if (value.length() <= MAX_ERROR_BODY_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_ERROR_BODY_LENGTH) + "...(truncated)";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record FlatRerankResponse(List<Score> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DashScopeRerankResponse(DashScopeOutput output) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DashScopeOutput(List<Score> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Score(Integer index,
                         @JsonProperty("relevance_score") Double relevanceScore) {
    }
}
