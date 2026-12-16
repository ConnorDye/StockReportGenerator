package com.connor.stockreportgenerator.error;

public class PoisonJobException extends RuntimeException {
    public PoisonJobException(String message) {
        super(message);
    }
}
