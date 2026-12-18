# embedding-rerank-router

基于 **Spring Boot 4.2.0** 与 **AgentScope Java 2.0.5** 的 Embedding / Rerank 模型 Starter。
通过配置管理多个厂商和多个模型，业务代码只依赖 `EmbeddingModelRouter` 和
`RerankModelRouter`，即可动态选择厂商与模型。

Java 包名：

- `io.github.loongmain.modelrouter.embedding`
- `io.github.loongmain.modelrouter.rerank`

当前版本为 `0.1.0-SNAPSHOT`，由父项目 `agent-starter-parent` 管理版本和依赖坐标。

## AgentScope 能力边界

AgentScope Java 2.0.5 已经提供 Embedding 能力：

- `EmbeddingModel`
- `OpenAITextEmbedding`
- `DashScopeTextEmbedding`
- `DashScopeMultiModalEmbedding`
- `OllamaTextEmbedding`

因此本项目的 Embedding 部分直接返回 AgentScope 的 `EmbeddingModel`，不重新实现 Embedding
协议和厂商 SDK 调用。

AgentScope Java 2.0.5 **没有提供独立的 RerankModel 接口**。本项目的 Rerank 部分按照
AgentScope 的响应式风格提供 `RerankModel` 扩展接口，底层复用 AgentScope 的
`HttpTransport` 和 `JsonUtils` 完成 HTTP 与 JSON 处理。当前支持 Cohere 兼容协议、Jina
协议、OpenRouter 协议和 DashScope 原生协议。

## 依赖

```xml
<repositories>
    <repository>
        <id>central-portal-snapshots</id>
        <name>Central Portal Snapshots</name>
        <url>https://central.sonatype.com/repository/maven-snapshots/</url>
        <releases>
            <enabled>false</enabled>
        </releases>
        <snapshots>
            <enabled>true</enabled>
        </snapshots>
    </repository>
</repositories>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.github.loongmain</groupId>
            <artifactId>agent-starter-parent</artifactId>
            <version>0.1.0-SNAPSHOT</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependency>
    <groupId>io.github.loongmain</groupId>
    <artifactId>embedding-rerank-router</artifactId>
</dependency>
```

项目使用 Spring Boot 自动配置，不需要额外的 `@Enable*` 注解。

## 配置

Embedding 和 Rerank 使用两个独立前缀，可以分别选择默认厂商和默认模型：

```yaml
loongmain:
  model-router:
    embedding:
      default-provider: dashscope
      providers:
        dashscope:
          protocol: dashscope
          api-key: ${DASHSCOPE_API_KEY}
          default-model: text
          models:
            text:
              model-name: text-embedding-v3
              dimensions: 1024

        openai:
          protocol: openai
          api-key: ${OPENAI_API_KEY}
          base-url: https://api.openai.com/v1
          default-model: small
          models:
            small:
              model-name: text-embedding-3-small
              dimensions: 1536

        local:
          protocol: ollama
          base-url: http://localhost:11434
          default-model: nomic
          models:
            nomic:
              model-name: nomic-embed-text
              dimensions: 768

    rerank:
      default-provider: jina
      providers:
        jina:
          protocol: jina
          api-key: ${JINA_API_KEY}
          default-model: rerank
          models:
            rerank:
              model-name: jina-reranker-v2-base-multilingual
              top-n: 3

        cohere:
          protocol: cohere
          api-key: ${COHERE_API_KEY}
          base-url: https://api.cohere.com
          default-model: rerank
          models:
            rerank:
              model-name: rerank-v3.5

        openrouter:
          protocol: openrouter
          api-key: ${OPENROUTER_API_KEY}
          default-model: multimodal
          models:
            multimodal:
              model-name: nvidia/nemotron-3.5-rerank-8b:free
              top-n: 3
```

完整示例见 [application-example.yml](src/main/resources/application-example.yml)。

### Embedding 配置

| 字段 | 层级 | 必填 | 说明 |
| --- | --- | --- | --- |
| `protocol` | 厂商 / 模型 | 否 | `openai`、`dashscope`、`dashscope-multimodal`、`ollama`；为空时使用厂商 key |
| `base-url` | 厂商 | 否 | 厂商 Base URL |
| `api-key` | 厂商 | 否 | OpenAI / DashScope 必填，Ollama 可省略 |
| `dimensions` | 厂商 / 模型 | 否 | 向量维度；模型级覆盖厂商级 |
| `default-model` | 厂商 | 否 | 默认模型别名；为空时使用第一个模型 |
| `model-name` | 模型 | 是 | 服务端真实模型名 |

支持的 Embedding 协议：

| protocol | AgentScope 实现 | 说明 |
| --- | --- | --- |
| `openai` | `OpenAITextEmbedding` | OpenAI 及 OpenAI 兼容 Embedding API，需要 `api-key` |
| `dashscope` | `DashScopeTextEmbedding` | 阿里云 DashScope 文本 Embedding，需要 `api-key` |
| `dashscope-multimodal` | `DashScopeMultiModalEmbedding` | DashScope 多模态 Embedding，支持文本和图片 Block |
| `ollama` | `OllamaTextEmbedding` | Ollama，默认 Base URL 为 `http://localhost:11434` |

建议显式配置 `dimensions`，特别是 Ollama：未配置时使用 AgentScope 自身默认值（Ollama 为
`-1`，表示维度未知）。

`agentscope-extensions-rag-simple` 中向量库、文档解析器和 PDF/Tika 等传递依赖已在本 Starter
中排除；如果还要使用 AgentScope `SimpleKnowledge` 的向量库能力，请在业务项目中按需添加对应
依赖。

### Rerank 配置

| 字段 | 层级 | 必填 | 说明 |
| --- | --- | --- | --- |
| `protocol` | 厂商 / 模型 | 否 | `cohere`、`jina`、`dashscope`、`openrouter`；为空时使用厂商 key |
| `base-url` | 厂商 | 否 | 厂商 Base URL；为空时使用协议默认值 |
| `api-key` | 厂商 | 否 | 配置后发送 `Authorization: Bearer <token>` |
| `endpoint-path` | 厂商 / 模型 | 否 | 端点路径；模型级覆盖厂商级，再回退到协议默认值 |
| `top-n` | 厂商 / 模型 | 否 | 默认返回数量；模型级覆盖厂商级 |
| `default-model` | 厂商 | 否 | 默认模型别名；为空时使用第一个模型 |
| `model-name` | 模型 | 是 | 服务端真实模型名 |

支持的 Rerank 协议：

| protocol | 默认 Base URL | 默认 Endpoint | 请求格式 |
| --- | --- | --- | --- |
| `cohere` | `https://api.cohere.com` | `/v2/rerank` | Cohere v2 格式，也适用于兼容协议厂商 |
| `jina` | `https://api.jina.ai` | `/v1/rerank` | 与 Cohere 相同的扁平请求/响应结构 |
| `dashscope` | `https://dashscope.aliyuncs.com` | `/api/v1/services/rerank/text-rerank/text-rerank` | DashScope `input` / `parameters` 嵌套格式 |
| `openrouter` | `https://openrouter.ai` | `/api/v1/rerank` | 扁平格式，支持字符串文档和 `{text, image}` 多模态文档对象 |

Cohere 兼容的第三方服务可以设置 `protocol: cohere`，再通过 `base-url` 和 `endpoint-path`
覆盖地址。DashScope 新模型或业务空间需要自定义域名时，配置 `base-url` 即可。

OpenRouter 的 `documents` 可以包含字符串，也可以包含带 `text` / `image` 字段的对象，
例如：

```yaml
loongmain:
  model-router:
    rerank:
      default-provider: openrouter
      providers:
        openrouter:
          protocol: openrouter
          api-key: ${OPENROUTER_API_KEY}
          models:
            multimodal:
              model-name: nvidia/nemotron-3.5-rerank-8b:free
```

```java
List<Map<String, String>> documents = List.of(
        Map.of("image", "https://example.com/cat.jpg"),
        Map.of("text", "A fluffy cat sitting on a windowsill."),
        Map.of("text", "A street map of downtown Berlin."));

List<RerankResult<Map<String, String>>> results = rerankRouter
        .getModel("openrouter", "multimodal")
        .rerank("a photograph of a cat", documents, 3)
        .block();
```

如果 Spring 容器中存在唯一的 `HttpTransport` Bean，Rerank 自动配置会使用它；否则使用
AgentScope 的 `HttpTransportFactory.getDefault()`。

## 使用

### Embedding

```java
@Autowired
EmbeddingModelRouter embeddingRouter;

EmbeddingModel model = embeddingRouter.getModel("openai", "small");
double[] vector = model.embed(TextBlock.builder().text("需要向量化的文本").build())
        .block();
```

返回值就是 AgentScope 的 `EmbeddingModel`，可以直接传给 AgentScope RAG：

```java
EmbeddingModel model = embeddingRouter.getModel("dashscope", "text");
SimpleKnowledge knowledge = SimpleKnowledge.builder()
        .embeddingModel(model)
        .embeddingStore(store)
        .build();
```

### Rerank

```java
@Autowired
RerankModelRouter rerankRouter;

RerankModel model = rerankRouter.getModel("jina", "rerank");
List<RerankResult<String>> results = model.rerank(
        "需要查询的问题",
        List.of("候选文档1", "候选文档2", "候选文档3"),
        5).block();
```

`RerankResult` 包含：

- `index`：文档在原始 `documents` 列表中的下标
- `document`：原始文档输入，类型与 `documents` 元素类型一致（通常为 String 或 Map）
- `relevanceScore`：相关性分数

如果 `topN` 传入 `null`，使用模型配置的 `top-n`；模型未配置时由服务端决定。`documents` 为
空列表时直接返回空结果，不发起 HTTP 请求。

`RerankModel` 的文档参数是泛型 `List<D>`，返回值是 `List<RerankResult<D>>`。如果协议支持
结构化文档，可以直接传入 `Map` 或自定义对象，结果会保留相同的 Java 类型，不会强制转换成
String。

### 动态切换

```java
EmbeddingModel embedding = embeddingRouter.getModel("dashscope", "text");
embeddingRouter.switchProvider("openai");
EmbeddingModel openaiEmbedding = embeddingRouter.getModel();

RerankModel rerank = rerankRouter.getModel("cohere", "rerank");
rerankRouter.switchProvider("jina");
RerankModel jinaRerank = rerankRouter.getModel();
```

查询可用配置：

```java
embeddingRouter.providers();
embeddingRouter.modelKeys("openai");
embeddingRouter.currentProvider();

rerankRouter.providers();
rerankRouter.modelKeys("jina");
rerankRouter.currentProvider();
```

## 行为说明

- 模型按「厂商 key + 模型别名」缓存，同一配置只创建一次；
- 模型按需创建，应用启动时不会创建 Embedding/Rerank 实例；
- 配置对象在运行期视为只读，修改配置对象不会刷新缓存；
- 未识别的配置项会导致绑定失败；
- Embedding 模型创建错误、Rerank 配置错误会带上厂商和模型信息；
- Rerank 的非 2xx 响应、无效 index、缺少 `relevance_score` 会通过 `RerankException` 暴露；
- 配置错误在第一次获取对应模型时校验，Rerank 请求错误在订阅 `Mono` 时暴露。

## 开发与构建

要求 JDK 21。本项目依赖父 POM：

```bash
# 1. 安装父 POM
mvn -f ../agent-starter-parent/pom.xml clean install -Dgpg.skip=true

# 2. 构建并测试当前 Starter
mvn -f pom.xml clean verify -Dgpg.skip=true
```

如果父项目和本项目不在同一父目录，请先发布父 POM，并将本项目 POM 的 `<relativePath>` 去掉
或置空。

## 发布

POM 已包含 Maven Central 所需的项目元数据、Apache-2.0 LICENSE、Source/Javadoc 生成配置，
并继承父 POM 的 GPG 签名和 `central-publishing-maven-plugin` 发布配置。

发布顺序：

1. 确认父项目 `agent-starter-parent` 的 `0.1.0-SNAPSHOT` 已发布；
2. 在 IDEA 中打开本项目，执行 Maven 工具窗口的 `clean` → `deploy`；
3. 或命令行执行：

```bash
mvn -f pom.xml clean deploy
```

发布前请确认 IDEA 使用的 `settings.xml` 包含 server id 为 `central` 的 Central Portal Token，
本机 GPG 私钥可用，并且 `io.github.loongmain` 的 SNAPSHOT 开关已经开启。Maven 3.10+ 的
`repositoryOrigins` 配置见父项目 README。

## License

本项目使用 [Apache License, Version 2.0](LICENSE)。
