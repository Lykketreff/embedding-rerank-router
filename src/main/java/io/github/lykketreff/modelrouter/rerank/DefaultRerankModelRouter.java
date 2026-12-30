package io.github.lykketreff.modelrouter.rerank;

import io.github.lykketreff.modelrouter.rerank.RerankRouterProperties.ModelConfig;
import io.github.lykketreff.modelrouter.rerank.RerankRouterProperties.ProviderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * {@link RerankModelRouter} 的默认实现。
 *
 * <p>模型按「厂商 key + 模型别名」缓存。配置对象在启动后视为只读。
 */
class DefaultRerankModelRouter implements RerankModelRouter {

    private static final Logger log = LoggerFactory.getLogger(DefaultRerankModelRouter.class);

    private final RerankRouterProperties properties;
    private final RerankModelFactory factory;
    private final Map<ModelCacheKey, RerankModel> cache = new ConcurrentHashMap<>();
    private final AtomicReference<String> activeProvider = new AtomicReference<>();

    DefaultRerankModelRouter(RerankRouterProperties properties, RerankModelFactory factory) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.factory = Objects.requireNonNull(factory, "factory");

        String configuredDefault = trimToNull(properties.getDefaultProvider());
        if (configuredDefault != null) {
            if (!properties.getProviders().containsKey(configuredDefault)) {
                throw new IllegalArgumentException(
                        "loongmain.model-router.rerank.default-provider 指向不存在的厂商: "
                                + configuredDefault + "，可选厂商: "
                                + properties.getProviders().keySet());
            }
            this.activeProvider.set(configuredDefault);
        } else {
            this.activeProvider.set(properties.getProviders().keySet().stream()
                    .findFirst()
                    .orElse(null));
        }
    }

    @Override
    public RerankModel getModel() {
        String provider = activeProvider.get();
        if (provider == null) {
            throw new IllegalStateException(
                    "没有配置任何 Rerank 厂商，请检查 loongmain.model-router.rerank.providers");
        }
        return getModel(provider);
    }

    @Override
    public RerankModel getModel(String provider) {
        return getModel(provider, defaultModelKeyOf(provider));
    }

    @Override
    public RerankModel getModel(String provider, String modelKey) {
        ProviderConfig providerConfig = providerConfig(provider);
        ModelConfig modelConfig = modelConfig(provider, modelKey);
        ResolvedRerankModel resolved = resolve(provider, modelKey, providerConfig, modelConfig);

        return cache.computeIfAbsent(new ModelCacheKey(provider, modelKey),
                key -> factory.create(resolved));
    }

    @Override
    public Set<String> providers() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(properties.getProviders().keySet()));
    }

    @Override
    public Set<String> modelKeys(String provider) {
        ProviderConfig providerConfig = providerConfig(provider);
        return Collections.unmodifiableSet(
                new LinkedHashSet<>(providerConfig.getModels().keySet()));
    }

    @Override
    public String defaultModelKeyOf(String provider) {
        ProviderConfig providerConfig = providerConfig(provider);
        String configuredDefault = trimToNull(providerConfig.getDefaultModel());
        if (configuredDefault != null) {
            if (!providerConfig.getModels().containsKey(configuredDefault)) {
                throw new IllegalArgumentException(
                        "厂商 " + provider + " 的 default-model 指向不存在的模型别名: "
                                + configuredDefault + "，可选模型: "
                                + providerConfig.getModels().keySet());
            }
            return configuredDefault;
        }
        return providerConfig.getModels().keySet().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "厂商 " + provider + " 未配置任何 Rerank 模型"));
    }

    @Override
    public void switchProvider(String provider) {
        providerConfig(provider);
        activeProvider.set(provider);
        log.info("Switched active rerank provider to {}", provider);
    }

    @Override
    public String currentProvider() {
        return activeProvider.get();
    }

    private ResolvedRerankModel resolve(String provider,
                                        String modelKey,
                                        ProviderConfig providerConfig,
                                        ModelConfig modelConfig) {
        String modelName = trimToNull(modelConfig.getModelName());
        if (modelName == null) {
            throw new IllegalArgumentException(
                    "Rerank 模型 " + provider + "/" + modelKey + " 未配置 model-name");
        }

        String protocol = firstNonBlank(
                modelConfig.getProtocol(),
                providerConfig.getProtocol(),
                provider);
        if (protocol == null) {
            throw new IllegalArgumentException(
                    "Rerank 模型 " + provider + "/" + modelKey + " 无法确定 protocol");
        }

        Integer topN = modelConfig.getTopN() != null
                ? modelConfig.getTopN()
                : providerConfig.getTopN();
        if (topN != null && topN <= 0) {
            throw new IllegalArgumentException(
                    "Rerank 模型 " + provider + "/" + modelKey
                            + " 的 top-n 必须大于 0，实际值: " + topN);
        }

        return new ResolvedRerankModel(
                provider,
                modelKey,
                protocol,
                providerConfig.getApiKey(),
                providerConfig.getBaseUrl(),
                firstNonBlank(modelConfig.getEndpointPath(), providerConfig.getEndpointPath()),
                modelName,
                topN);
    }

    private ProviderConfig providerConfig(String provider) {
        ProviderConfig providerConfig = properties.getProviders().get(provider);
        if (providerConfig == null) {
            throw new IllegalArgumentException(
                    "未配置的 Rerank 厂商: " + provider
                            + "，可选厂商: " + properties.getProviders().keySet());
        }
        return providerConfig;
    }

    private ModelConfig modelConfig(String provider, String modelKey) {
        ModelConfig modelConfig = providerConfig(provider).getModels().get(modelKey);
        if (modelConfig == null) {
            throw new IllegalArgumentException(
                    "厂商 " + provider + " 下无 Rerank 模型别名: " + modelKey
                            + "，可选模型: " + providerConfig(provider).getModels().keySet());
        }
        return modelConfig;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            String trimmed = trimToNull(value);
            if (trimmed != null) {
                return trimmed;
            }
        }
        return null;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record ModelCacheKey(String provider, String modelKey) {
    }
}
