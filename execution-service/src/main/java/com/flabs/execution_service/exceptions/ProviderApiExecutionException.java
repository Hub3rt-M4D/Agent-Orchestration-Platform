package com.flabs.execution_service.exceptions;

import org.springframework.http.HttpStatus;

public class ProviderApiExecutionException extends RuntimeException {

    private final String provider;
    private final HttpStatus status;
    private final String errorCode;
    private final String providerMessage;

    public ProviderApiExecutionException(
            String provider,
            HttpStatus status,
            String errorCode,
            String providerMessage,
            Throwable cause) {
        super(providerMessage, cause);
        this.provider = provider;
        this.status = status;
        this.errorCode = errorCode;
        this.providerMessage = providerMessage;
    }

    public String provider() {
        return provider;
    }

    public HttpStatus status() {
        return status;
    }

    public String errorCode() {
        return errorCode;
    }

    public String providerMessage() {
        return providerMessage;
    }
}
