package io.github.lykketreff.modelrouter.embedding;

import io.agentscope.core.embedding.EmbeddingModel;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Embedding 模型路由自动配置。
 */
@AutoConfiguration
@ConditionalOnClass(EmbeddingModel.class)
@EnableConfigurationProperties(EmbeddingRouterProperties.class)
public class EmbeddingRouterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public EmbeddingModelRouter embeddingModelRouter(EmbeddingRouterProperties properties) {
        return new DefaultEmbeddingModelRouter(properties, new EmbeddingModelFactory());
    }
}
