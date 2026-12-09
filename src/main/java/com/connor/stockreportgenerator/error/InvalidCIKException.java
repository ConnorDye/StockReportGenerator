package com.connor.stockreportgenerator.error;

public class InvalidCIKException extends RuntimeException{
    public InvalidCIKException(String message) {
        super(message);
    }
}
