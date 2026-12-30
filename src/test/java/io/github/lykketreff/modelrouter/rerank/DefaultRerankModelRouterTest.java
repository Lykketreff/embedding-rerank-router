package io.github.lykketreff.modelrouter.rerank;

import io.agentscope.core.model.transport.HttpRequest;
import io.agentscope.core.util.JsonUtils;
import io.github.lykketreff.modelrouter.embeddingrerank.FakeHttpTransport;
import io.github.lykketreff.modelrouter.rerank.RerankRouterProperties.ModelConfig;
import io.github.lykketreff.modelrouter.rerank.RerankRouterProperties.ProviderConfig;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultRerankModelRouterTest {

    @Test
    @SuppressWarnings("unchecked")
    void callsCohereCompatibleApiAndMapsResults() {
        RerankRouterProperties properties = new RerankRouterProperties();
        properties.setDefaultProvider("cohere");
        ProviderConfig provider = provider(
                "cohere", "cohere-key", "https://api.example.test/", null, 5);
        model(provider, "rerank", "rerank-v3.5", "/v9/rerank", 2);
        properties.getProviders().put("cohere", provider);

        FakeHttpTransport transport = new FakeHttpTransport(FakeHttpTransport.jsonResponse(
                200,
                """
                {
                  "results": [
                    {"index": 1, "relevance_score": 0.93},
                    {"index": 0, "relevance_score": 0.21}
                  ],
                  "meta": {"billed_units": {"search_units": 1}}
                }
                """));
        RerankModelRouter router = router(properties, transport);

        RerankModel model = router.getModel();
        assertSame(model, router.getModel("cohere", "rerank"));
        assertEquals("rerank-v3.5", model.getModelName());

        List<RerankResult<String>> results =
                model.rerank("query", List.of("doc-a", "doc-b")).block();
        assertNotNull(results);
        assertEquals(2, results.size());
        assertEquals(new RerankResult<>(1, "doc-b", 0.93), results.get(0));
        assertEquals(new RerankResult<>(0, "doc-a", 0.21), results.get(1));

        HttpRequest request = transport.lastRequest();
        assertNotNull(request);
        assertEquals("POST", request.getMethod());
        assertEquals("https://api.example.test/v9/rerank", request.getUrl());
        assertEquals("Bearer cohere-key", request.getHeaders().get("Authorization"));

        Map<String, Object> body = JsonUtils.getJsonCodec().fromJson(request.getBody(), Map.class);
        assertEquals("rerank-v3.5", body.get("model"));
        assertEquals("query", body.get("query"));
        assertEquals(List.of("doc-a", "doc-b"), body.get("documents"));
        assertEquals(2, body.get("top_n"));
        assertEquals(false, body.get("return_documents"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void usesJinaDefaultsAndAllowsPerCallTopNAndDefaultTopN() {
        RerankRouterProperties properties = new RerankRouterProperties();
        ProviderConfig provider = provider("jina", "jina-key", null, null, null);
        model(provider, "rerank", "jina-reranker-v2-base-multilingual", null, null);
        properties.getProviders().put("jina", provider);

        FakeHttpTransport transport = new FakeHttpTransport(FakeHttpTransport.jsonResponse(
                200,
                """
                {"results": [{"index": 0, "relevance_score": 0.8}]}
                """));
        RerankModelRouter router = router(properties, transport);
        RerankModel model = router.getModel("jina", "rerank");

        List<RerankResult<String>> results =
                model.rerank("query", List.of("doc-a", "doc-b"), 1).block();
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("https://api.jina.ai/v1/rerank", transport.lastRequest().getUrl());

        Map<String, Object> body =
                JsonUtils.getJsonCodec().fromJson(transport.lastRequest().getBody(), Map.class);
        assertEquals(1, body.get("top_n"));
        assertFalse(body.containsKey("unexpected"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void callsOpenRouterWithTextAndImageDocuments() {
        RerankRouterProperties properties = new RerankRouterProperties();
        properties.setDefaultProvider("openrouter");
        ProviderConfig provider = provider("openrouter", "openrouter-key", null, null, 3);
        model(provider, "multimodal", "nvidia/nemotron-3.5-rerank-8b:free", null, null);
        properties.getProviders().put("openrouter", provider);

        FakeHttpTransport transport = new FakeHttpTransport(FakeHttpTransport.jsonResponse(
                200,
                """
                {
                  "id": "gen-rerank-1",
                  "provider": "nvidia",
                  "results": [
                    {"index": 2, "relevance_score": 0.98, "document": {"image": "https://example.test/cat.jpg"}},
                    {"index": 1, "relevance_score": 0.42},
                    {"index": 0, "relevance_score": 0.05}
                  ]
                }
                """));

        RerankModel model = router(properties, transport).getModel("openrouter");
        List<Map<String, String>> documents = List.of(
                Map.of("image", "https://example.test/cat.jpg"),
                Map.of("text", "A fluffy cat sitting on a windowsill in the sun."),
                Map.of("text", "A street map of downtown Berlin."));

        List<RerankResult<Map<String, String>>> results = model
                .rerank("a photograph of a cat", documents)
                .block();
        assertNotNull(results);
        assertEquals(3, results.size());
        assertEquals(new RerankResult<>(2, documents.get(2), 0.98), results.get(0));
        assertEquals(1, results.get(1).index());
        assertEquals("A fluffy cat sitting on a windowsill in the sun.",
                results.get(1).document().get("text"));

        HttpRequest request = transport.lastRequest();
        assertNotNull(request);
        assertEquals("https://openrouter.ai/api/v1/rerank", request.getUrl());
        assertEquals("Bearer openrouter-key", request.getHeaders().get("Authorization"));

        Map<String, Object> body =
                JsonUtils.getJsonCodec().fromJson(request.getBody(), Map.class);
        assertEquals("nvidia/nemotron-3.5-rerank-8b:free", body.get("model"));
        assertEquals("a photograph of a cat", body.get("query"));
        assertEquals(3, body.get("top_n"));
        assertEquals(false, body.get("return_documents"));

        List<Map<String, String>> sentDocuments =
                (List<Map<String, String>>) body.get("documents");
        assertEquals(documents, sentDocuments);
        assertEquals("https://example.test/cat.jpg", sentDocuments.get(0).get("image"));
        assertFalse(sentDocuments.get(0).containsKey("text"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void callsDashScopeNativeApiAndMapsNestedResults() {
        RerankRouterProperties properties = new RerankRouterProperties();
        ProviderConfig provider = provider(
                "dashscope",
                "dashscope-key",
                "https://dashscope.example.test",
                "/api/v1/services/rerank/text-rerank/text-rerank",
                3);
        model(provider, "gte", "gte-rerank-v2", null, null);
        properties.getProviders().put("dashscope", provider);

        FakeHttpTransport transport = new FakeHttpTransport(FakeHttpTransport.jsonResponse(
                200,
                """
                {
                  "output": {
                    "results": [
                      {"index": 0, "relevance_score": 0.97},
                      {"index": 1, "relevance_score": 0.42}
                    ]
                  },
                  "request_id": "req-1"
                }
                """));
        RerankModelRouter router = router(properties, transport);

        List<RerankResult<String>> results =
                router.getModel("dashscope").rerank("query", List.of("doc-a", "doc-b")).block();
        assertNotNull(results);
        assertEquals(2, results.size());
        assertEquals(0, results.get(0).index());
        assertEquals("doc-a", results.get(0).document());
        assertEquals(0.42, results.get(1).relevanceScore());

        Map<String, Object> body = JsonUtils.getJsonCodec()
                .fromJson(transport.lastRequest().getBody(), Map.class);
        Map<String, Object> input = (Map<String, Object>) body.get("input");
        Map<String, Object> parameters = (Map<String, Object>) body.get("parameters");
        assertEquals("query", input.get("query"));
        assertEquals(List.of("doc-a", "doc-b"), input.get("documents"));
        assertEquals(3, parameters.get("top_n"));
        assertEquals(false, parameters.get("return_documents"));
    }

    @Test
    void cachesModelsAndSwitchesDefaultProvider() {
        RerankRouterProperties properties = new RerankRouterProperties();
        ProviderConfig first = provider("cohere", "key", "https://first.test", null, 1);
        model(first, "rerank", "rerank-v3.5", null, null);
        properties.getProviders().put("first", first);
        ProviderConfig second = provider("jina", "key", "https://second.test", null, 1);
        model(second, "rerank", "jina-reranker", null, null);
        properties.getProviders().put("second", second);

        RerankModelRouter router = router(properties, new FakeHttpTransport());

        assertEquals("first", router.currentProvider());
        RerankModel firstModel = router.getModel();
        assertSame(firstModel, router.getModel("first", "rerank"));

        router.switchProvider("second");
        assertEquals("second", router.currentProvider());
        RerankModel secondModel = router.getModel();
        assertEquals("jina-reranker", secondModel.getModelName());
        assertTrue(router.providers().containsAll(List.of("first", "second")));
        assertEquals(List.of("rerank"), List.copyOf(router.modelKeys("second")));
        assertEquals("rerank", router.defaultModelKeyOf("first"));
    }

    @Test
    void rejectsInvalidRerankConfigurationAndPropagatesHttpErrors() {
        RerankRouterProperties properties = new RerankRouterProperties();
        ProviderConfig provider = provider("cohere", "key", "https://api.test", null, 0);
        model(provider, "rerank", "rerank-v3.5", null, null);
        properties.getProviders().put("cohere", provider);
        RerankModelRouter router = router(properties, new FakeHttpTransport());

        assertThrows(IllegalArgumentException.class, () -> router.getModel("cohere", "rerank"));

        RerankRouterProperties badProtocol = new RerankRouterProperties();
        ProviderConfig unsupported = provider("unknown", "key", "https://api.test", null, 1);
        model(unsupported, "rerank", "rerank-v3.5", null, null);
        badProtocol.getProviders().put("unknown", unsupported);
        IllegalArgumentException protocolError = assertThrows(
                IllegalArgumentException.class,
                () -> router(badProtocol, new FakeHttpTransport()).getModel("unknown", "rerank"));
        assertTrue(protocolError.getMessage().contains("protocol"));

        RerankRouterProperties missingName = new RerankRouterProperties();
        ProviderConfig noName = provider("cohere", "key", "https://api.test", null, 1);
        model(noName, "rerank", null, null, null);
        missingName.getProviders().put("cohere", noName);
        IllegalArgumentException nameError = assertThrows(
                IllegalArgumentException.class,
                () -> router(missingName, new FakeHttpTransport()).getModel("cohere", "rerank"));
        assertTrue(nameError.getMessage().contains("model-name"));

        RerankRouterProperties httpErrorProperties = new RerankRouterProperties();
        ProviderConfig httpProvider = provider("cohere", "key", "https://api.test", null, 1);
        model(httpProvider, "rerank", "rerank-v3.5", null, null);
        httpErrorProperties.getProviders().put("cohere", httpProvider);
        FakeHttpTransport unauthorized = new FakeHttpTransport(
                FakeHttpTransport.jsonResponse(401, "{\"message\":\"invalid api key\"}"));
        RerankModel unauthorizedModel =
                router(httpErrorProperties, unauthorized).getModel("cohere", "rerank");
        RerankException httpError = assertThrows(
                RerankException.class,
                () -> unauthorizedModel.rerank("query", List.of("doc-a")).block());
        assertTrue(httpError.getMessage().contains("status=401"));
        assertTrue(httpError.getMessage().contains("invalid api key"));

        RerankRouterProperties noModels = new RerankRouterProperties();
        ProviderConfig emptyProvider = provider("cohere", "key", "https://api.test", null, 1);
        noModels.getProviders().put("cohere", emptyProvider);
        assertThrows(IllegalArgumentException.class,
                () -> router(noModels, new FakeHttpTransport()).getModel("cohere"));

        RerankRouterProperties invalidDefault = new RerankRouterProperties();
        invalidDefault.setDefaultProvider("missing");
        assertThrows(IllegalArgumentException.class,
                () -> router(invalidDefault, new FakeHttpTransport()));
    }

    @Test
    void rejectsInvalidInputAndShortCircuitsEmptyDocuments() {
        RerankRouterProperties properties = new RerankRouterProperties();
        ProviderConfig provider = provider("cohere", "key", "https://api.test", null, 1);
        model(provider, "rerank", "rerank-v3.5", null, null);
        properties.getProviders().put("cohere", provider);
        FakeHttpTransport transport = new FakeHttpTransport();
        RerankModel model = router(properties, transport).getModel("cohere", "rerank");

        List<RerankResult<String>> empty =
                model.rerank("query", List.<String>of()).block();
        assertNotNull(empty);
        assertTrue(empty.isEmpty());
        assertNull(transport.lastRequest());

        assertThrows(RerankException.class,
                () -> model.rerank(" ", List.of("doc-a")).block());
        assertThrows(RerankException.class,
                () -> model.rerank("query", List.of("doc-a"), 0).block());
    }

    private static RerankModelRouter router(RerankRouterProperties properties,
                                            FakeHttpTransport transport) {
        return new DefaultRerankModelRouter(properties, new RerankModelFactory(transport));
    }

    private static ProviderConfig provider(String protocol,
                                          String apiKey,
                                          String baseUrl,
                                          String endpointPath,
                                          Integer topN) {
        ProviderConfig provider = new ProviderConfig();
        provider.setProtocol(protocol);
        provider.setApiKey(apiKey);
        provider.setBaseUrl(baseUrl);
        provider.setEndpointPath(endpointPath);
        provider.setTopN(topN);
        return provider;
    }

    private static ModelConfig model(ProviderConfig provider,
                                     String modelKey,
                                     String modelName,
                                     String endpointPath,
                                     Integer topN) {
        ModelConfig model = new ModelConfig();
        model.setModelName(modelName);
        model.setEndpointPath(endpointPath);
        model.setTopN(topN);
        provider.getModels().put(modelKey, model);
        return model;
    }
}
