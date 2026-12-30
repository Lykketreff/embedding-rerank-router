package io.github.lykketreff.modelrouter.embedding;

import io.agentscope.core.embedding.EmbeddingModel;
import io.github.lykketreff.modelrouter.embedding.EmbeddingRouterProperties.ModelConfig;
import io.github.lykketreff.modelrouter.embedding.EmbeddingRouterProperties.ProviderConfig;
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
 * {@link EmbeddingModelRouter} 的默认实现。
 *
 * <p>模型按「厂商 key + 模型别名」缓存。配置对象在启动后视为只读。
 */
class DefaultEmbeddingModelRouter implements EmbeddingModelRouter {

    private static final Logger log = LoggerFactory.getLogger(DefaultEmbeddingModelRouter.class);

    private final EmbeddingRouterProperties properties;
    private final EmbeddingModelFactory factory;
    private final Map<ModelCacheKey, EmbeddingModel> cache = new ConcurrentHashMap<>();
    private final AtomicReference<String> activeProvider = new AtomicReference<>();

    DefaultEmbeddingModelRouter(EmbeddingRouterProperties properties,
                                EmbeddingModelFactory factory) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.factory = Objects.requireNonNull(factory, "factory");

        String configuredDefault = trimToNull(properties.getDefaultProvider());
        if (configuredDefault != null) {
            if (!properties.getProviders().containsKey(configuredDefault)) {
                throw new IllegalArgumentException(
                        "loongmain.model-router.embedding.default-provider 指向不存在的厂商: "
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
    public EmbeddingModel getModel() {
        String provider = activeProvider.get();
        if (provider == null) {
            throw new IllegalStateException(
                    "没有配置任何 Embedding 厂商，请检查 loongmain.model-router.embedding.providers");
        }
        return getModel(provider);
    }

    @Override
    public EmbeddingModel getModel(String provider) {
        return getModel(provider, defaultModelKeyOf(provider));
    }

    @Override
    public EmbeddingModel getModel(String provider, String modelKey) {
        ProviderConfig providerConfig = providerConfig(provider);
        ModelConfig modelConfig = modelConfig(provider, modelKey);
        ResolvedEmbeddingModel resolved = resolve(provider, modelKey, providerConfig, modelConfig);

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
                        "厂商 " + provider + " 未配置任何 Embedding 模型"));
    }

    @Override
    public void switchProvider(String provider) {
        providerConfig(provider);
        activeProvider.set(provider);
        log.info("Switched active embedding provider to {}", provider);
    }

    @Override
    public String currentProvider() {
        return activeProvider.get();
    }

    private ResolvedEmbeddingModel resolve(String provider,
                                           String modelKey,
                                           ProviderConfig providerConfig,
                                           ModelConfig modelConfig) {
        String modelName = trimToNull(modelConfig.getModelName());
        if (modelName == null) {
            throw new IllegalArgumentException(
                    "Embedding 模型 " + provider + "/" + modelKey + " 未配置 model-name");
        }

        String protocol = firstNonBlank(
                modelConfig.getProtocol(),
                providerConfig.getProtocol(),
                provider);
        if (protocol == null) {
            throw new IllegalArgumentException(
                    "Embedding 模型 " + provider + "/" + modelKey + " 无法确定 protocol");
        }

        Integer dimensions = modelConfig.getDimensions() != null
                ? modelConfig.getDimensions()
                : providerConfig.getDimensions();
        if (dimensions != null && dimensions <= 0) {
            throw new IllegalArgumentException(
                    "Embedding 模型 " + provider + "/" + modelKey
                            + " 的 dimensions 必须大于 0，实际值: " + dimensions);
        }

        return new ResolvedEmbeddingModel(
                provider,
                modelKey,
                protocol,
                providerConfig.getApiKey(),
                providerConfig.getBaseUrl(),
                modelName,
                dimensions);
    }

    private ProviderConfig providerConfig(String provider) {
        ProviderConfig providerConfig = properties.getProviders().get(provider);
        if (providerConfig == null) {
            throw new IllegalArgumentException(
                    "未配置的 Embedding 厂商: " + provider
                            + "，可选厂商: " + properties.getProviders().keySet());
        }
        return providerConfig;
    }

    private ModelConfig modelConfig(String provider, String modelKey) {
        ModelConfig modelConfig = providerConfig(provider).getModels().get(modelKey);
        if (modelConfig == null) {
            throw new IllegalArgumentException(
                    "厂商 " + provider + " 下无 Embedding 模型别名: " + modelKey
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
