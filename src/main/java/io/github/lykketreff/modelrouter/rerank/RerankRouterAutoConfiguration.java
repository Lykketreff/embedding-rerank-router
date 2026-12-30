package io.github.lykketreff.modelrouter.rerank;

import io.agentscope.core.model.transport.HttpTransport;
import io.agentscope.core.model.transport.HttpTransportFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Rerank 模型路由自动配置。
 */
@AutoConfiguration
@ConditionalOnClass(HttpTransport.class)
@EnableConfigurationProperties(RerankRouterProperties.class)
public class RerankRouterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public RerankModelRouter rerankModelRouter(
            RerankRouterProperties properties,
            ObjectProvider<HttpTransport> transportProvider) {
        HttpTransport transport = transportProvider.getIfUnique(HttpTransportFactory::getDefault);
        return new DefaultRerankModelRouter(properties, new RerankModelFactory(transport));
    }
}
