package io.github.lykketreff.modelrouter.rerank;

import java.util.Set;

/**
 * Rerank 模型路由入口。
 *
 * <p>业务代码按「厂商 key + 模型别名」取得 {@link RerankModel}，切换厂商或模型无需修改
 * 业务代码。所有配置来自 {@code loongmain.model-router.rerank.*}。
 */
public interface RerankModelRouter {

    /**
     * 使用当前激活厂商的默认模型。
     */
    RerankModel getModel();

    /**
     * 使用指定厂商的默认模型。
     */
    RerankModel getModel(String provider);

    /**
     * 使用指定厂商和模型别名对应的 Rerank 模型。
     */
    RerankModel getModel(String provider, String modelKey);

    /**
     * 已配置的厂商 key。
     */
    Set<String> providers();

    /**
     * 指定厂商下已配置的模型别名。
     */
    Set<String> modelKeys(String provider);

    /**
     * 指定厂商的默认模型别名。
     */
    String defaultModelKeyOf(String provider);

    /**
     * 运行时切换当前激活厂商。
     */
    void switchProvider(String provider);

    /**
     * 当前激活厂商；未配置任何厂商时返回 {@code null}。
     */
    String currentProvider();
}
