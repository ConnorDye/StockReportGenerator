package com.connor.stockreportgenerator.error;

public class ValidRetryJobException extends RuntimeException {
    public ValidRetryJobException(String message, Exception exception) {
        super(message, exception);
    }
}
