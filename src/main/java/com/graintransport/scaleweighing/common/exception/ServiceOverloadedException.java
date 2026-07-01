package com.graintransport.scaleweighing.common.exception;

public class ServiceOverloadedException extends RuntimeException {

    public ServiceOverloadedException(String message) {
        super(message);
    }
}
