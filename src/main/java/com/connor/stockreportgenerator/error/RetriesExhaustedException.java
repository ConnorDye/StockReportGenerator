package com.connor.stockreportgenerator.error;

public class RetriesExhaustedException extends RuntimeException{
    public RetriesExhaustedException(String message, Exception exception) {
        super(message, exception);
    }
}
