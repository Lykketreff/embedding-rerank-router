package io.github.lykketreff.modelrouter.rerank;

/**
 * Rerank 调用异常。
 */
public class RerankException extends RuntimeException {

    public RerankException(String message) {
        super(message);
    }

    public RerankException(String message, Throwable cause) {
        super(message, cause);
    }
}
