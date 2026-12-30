package io.github.lykketreff.modelrouter.embedding;

import io.agentscope.core.embedding.EmbeddingModel;
import io.agentscope.core.embedding.dashscope.DashScopeMultiModalEmbedding;
import io.agentscope.core.embedding.dashscope.DashScopeTextEmbedding;
import io.agentscope.core.embedding.ollama.OllamaTextEmbedding;
import io.agentscope.core.embedding.openai.OpenAITextEmbedding;
import io.github.lykketreff.modelrouter.embedding.EmbeddingRouterProperties.ModelConfig;
import io.github.lykketreff.modelrouter.embedding.EmbeddingRouterProperties.ProviderConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultEmbeddingModelRouterTest {

    @Test
    void routesToOfficialAgentScopeEmbeddingImplementations() {
        EmbeddingRouterProperties properties = new EmbeddingRouterProperties();
        properties.setDefaultProvider("openai");

        ProviderConfig openai = provider("openai", "openai-key", null);
        model(openai, "small", "text-embedding-3-small", 1536);
        properties.getProviders().put("openai", openai);

        ProviderConfig dashscope = provider("dashscope", "dashscope-key", null);
        model(dashscope, "v3", "text-embedding-v3", 1024);
        properties.getProviders().put("dashscope", dashscope);

        ProviderConfig multimodal = provider("dashscope-multimodal", "dashscope-key", null);
        model(multimodal, "mm", "multimodal-embedding-v1", 1024);
        properties.getProviders().put("multimodal", multimodal);

        ProviderConfig ollama = provider("ollama", null, "http://localhost:11434");
        model(ollama, "nomic", "nomic-embed-text", 768);
        properties.getProviders().put("ollama", ollama);

        EmbeddingModelRouter router = router(properties);

        EmbeddingModel openaiModel = router.getModel();
        assertInstanceOf(OpenAITextEmbedding.class, openaiModel);
        assertEquals("text-embedding-3-small", openaiModel.getModelName());
        assertEquals(1536, openaiModel.getDimensions());
        assertSame(openaiModel, router.getModel());
        assertSame(openaiModel, router.getModel("openai", "small"));

        EmbeddingModel dashscopeModel = router.getModel("dashscope");
        assertInstanceOf(DashScopeTextEmbedding.class, dashscopeModel);
        assertEquals(1024, dashscopeModel.getDimensions());

        EmbeddingModel multimodalModel = router.getModel("multimodal");
        assertInstanceOf(DashScopeMultiModalEmbedding.class, multimodalModel);

        EmbeddingModel ollamaModel = router.getModel("ollama");
        assertInstanceOf(OllamaTextEmbedding.class, ollamaModel);
        assertEquals("nomic-embed-text", ollamaModel.getModelName());
        assertEquals(768, ollamaModel.getDimensions());

        router.switchProvider("ollama");
        assertEquals("ollama", router.currentProvider());
        assertSame(ollamaModel, router.getModel());
    }

    @Test
    void supportsModelLevelProtocolOverride() {
        EmbeddingRouterProperties properties = new EmbeddingRouterProperties();
        ProviderConfig relay = provider("ollama", "relay-key", "http://localhost:11434");
        ModelConfig model = model(relay, "cloud", "text-embedding-3-large", 3072);
        model.setProtocol("openai");
        properties.getProviders().put("relay", relay);

        EmbeddingModelRouter router = router(properties);

        EmbeddingModel modelInstance = router.getModel("relay", "cloud");
        assertInstanceOf(OpenAITextEmbedding.class, modelInstance);
        assertEquals("text-embedding-3-large", modelInstance.getModelName());
        assertEquals(3072, modelInstance.getDimensions());
    }

    @Test
    void rejectsInvalidEmbeddingConfiguration() {
        EmbeddingRouterProperties missingName = new EmbeddingRouterProperties();
        ProviderConfig provider = provider("openai", "test-key", null);
        ModelConfig model = new ModelConfig();
        provider.getModels().put("broken", model);
        missingName.getProviders().put("openai", provider);

        IllegalArgumentException modelNameError = assertThrows(
                IllegalArgumentException.class,
                () -> router(missingName).getModel("openai", "broken"));
        assertTrue(modelNameError.getMessage().contains("model-name"));

        EmbeddingRouterProperties badDimensions = new EmbeddingRouterProperties();
        ProviderConfig badProvider = provider("openai", "test-key", null);
        model(badProvider, "small", "text-embedding-3-small", 0);
        badDimensions.getProviders().put("openai", badProvider);
        assertThrows(
                IllegalArgumentException.class,
                () -> router(badDimensions).getModel("openai", "small"));

        EmbeddingRouterProperties unsupported = new EmbeddingRouterProperties();
        ProviderConfig unsupportedProvider =
                provider("gemini", "test-key", null);
        model(unsupportedProvider, "embed", "text-embedding-004", 768);
        unsupported.getProviders().put("gemini", unsupportedProvider);
        IllegalArgumentException protocolError = assertThrows(
                IllegalArgumentException.class,
                () -> router(unsupported).getModel("gemini", "embed"));
        assertTrue(protocolError.getMessage().contains("protocol"));

        EmbeddingRouterProperties invalidDefault = new EmbeddingRouterProperties();
        invalidDefault.setDefaultProvider("missing");
        assertThrows(IllegalArgumentException.class, () -> router(invalidDefault));
    }

    @Test
    void wrapsAgentScopeBuilderErrorsAndRoutesUnknownAliases() {
        EmbeddingRouterProperties properties = new EmbeddingRouterProperties();
        ProviderConfig openai = provider("openai", null, null);
        model(openai, "small", "text-embedding-3-small", 1536);
        properties.getProviders().put("openai", openai);
        EmbeddingModelRouter router = router(properties);

        IllegalStateException apiKeyError = assertThrows(
                IllegalStateException.class,
                () -> router.getModel("openai", "small"));
        assertTrue(apiKeyError.getMessage().contains("apiKey"));
        assertTrue(apiKeyError.getMessage().contains("openai/small"));

        assertThrows(IllegalArgumentException.class, () -> router.getModel("unknown"));
        assertThrows(IllegalArgumentException.class, () -> router.getModel("openai", "unknown"));

        EmbeddingRouterProperties empty = new EmbeddingRouterProperties();
        EmbeddingModelRouter emptyRouter = router(empty);
        assertThrows(IllegalStateException.class, emptyRouter::getModel);
    }

    private static EmbeddingModelRouter router(EmbeddingRouterProperties properties) {
        return new DefaultEmbeddingModelRouter(properties, new EmbeddingModelFactory());
    }

    private static ProviderConfig provider(String protocol, String apiKey, String baseUrl) {
        ProviderConfig provider = new ProviderConfig();
        provider.setProtocol(protocol);
        provider.setApiKey(apiKey);
        provider.setBaseUrl(baseUrl);
        return provider;
    }

    private static ModelConfig model(ProviderConfig provider,
                                     String modelKey,
                                     String modelName,
                                     int dimensions) {
        ModelConfig model = new ModelConfig();
        model.setModelName(modelName);
        model.setDimensions(dimensions);
        provider.getModels().put(modelKey, model);
        return model;
    }
}
