package io.github.loongmain.modelrouter.embeddingrerank;

import io.agentscope.core.embedding.openai.OpenAITextEmbedding;
import io.github.loongmain.modelrouter.embedding.EmbeddingModelRouter;
import io.github.loongmain.modelrouter.embedding.EmbeddingRouterAutoConfiguration;
import io.github.loongmain.modelrouter.rerank.RerankModelRouter;
import io.github.loongmain.modelrouter.rerank.RerankRouterAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmbeddingRerankRouterAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    EmbeddingRouterAutoConfiguration.class,
                    RerankRouterAutoConfiguration.class))
            .withUserConfiguration(TestTransportConfiguration.class);

    @Test
    void bindsBothRoutersAndUsesHttpTransportBean() {
        contextRunner
                .withPropertyValues(
                        "model-router.embedding.default-provider=openai",
                        "model-router.embedding.providers.openai.protocol=openai",
                        "model-router.embedding.providers.openai.api-key=embedding-key",
                        "model-router.embedding.providers.openai.default-model=small",
                        "model-router.embedding.providers.openai.models.small.model-name="
                                + "text-embedding-3-small",
                        "model-router.embedding.providers.openai.models.small.dimensions=1536",
                        "model-router.rerank.default-provider=cohere",
                        "model-router.rerank.providers.cohere.protocol=cohere",
                        "model-router.rerank.providers.cohere.api-key=rerank-key",
                        "model-router.rerank.providers.cohere.default-model=rerank",
                        "model-router.rerank.providers.cohere.top-n=1",
                        "model-router.rerank.providers.cohere.models.rerank.model-name="
                                + "rerank-v3.5")
                .run(context -> {
                    assertNull(context.getStartupFailure());

                    EmbeddingModelRouter embeddingRouter =
                            context.getBean(EmbeddingModelRouter.class);
                    assertInstanceOf(OpenAITextEmbedding.class,
                            embeddingRouter.getModel());
                    assertEquals(1536, embeddingRouter.getModel().getDimensions());

                    RerankModelRouter rerankRouter = context.getBean(RerankModelRouter.class);
                    assertNotNull(rerankRouter.getModel());

                    FakeHttpTransport transport = context.getBean(FakeHttpTransport.class);
                    List<?> results = rerankRouter.getModel()
                            .rerank("query", List.of("doc-a", "doc-b"))
                            .block();
                    assertNotNull(results);
                    assertEquals(1, results.size());
                    assertEquals("https://api.cohere.com/v2/rerank",
                            transport.lastRequest().getUrl());
                    assertEquals("Bearer rerank-key",
                            transport.lastRequest().getHeaders().get("Authorization"));
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class TestTransportConfiguration {

        @Bean
        FakeHttpTransport fakeHttpTransport() {
            return new FakeHttpTransport(FakeHttpTransport.jsonResponse(
                    200,
                    """
                    {"results": [{"index": 1, "relevance_score": 0.88}]}
                    """));
        }
    }
}
