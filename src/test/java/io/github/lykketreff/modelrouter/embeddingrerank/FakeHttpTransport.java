package io.github.lykketreff.modelrouter.embeddingrerank;

import io.agentscope.core.model.transport.HttpRequest;
import io.agentscope.core.model.transport.HttpResponse;
import io.agentscope.core.model.transport.HttpTransport;
import reactor.core.publisher.Flux;

/**
 * 测试用 AgentScope HttpTransport：记录最后一次请求并返回预设响应。
 */
public final class FakeHttpTransport implements HttpTransport {

    private HttpResponse response;
    private HttpRequest request;

    public FakeHttpTransport() {
    }

    public FakeHttpTransport(HttpResponse response) {
        this.response = response;
    }

    public void setResponse(HttpResponse response) {
        this.response = response;
    }

    public HttpRequest lastRequest() {
        return request;
    }

    public static HttpResponse jsonResponse(int statusCode, String body) {
        return HttpResponse.builder().statusCode(statusCode).body(body).build();
    }

    @Override
    public HttpResponse execute(HttpRequest request) {
        this.request = request;
        return response;
    }

    @Override
    public Flux<String> stream(HttpRequest request) {
        this.request = request;
        return Flux.empty();
    }

    @Override
    public void close() {
    }
}
