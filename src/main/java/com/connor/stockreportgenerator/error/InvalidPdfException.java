package com.connor.stockreportgenerator.error;

public class InvalidPdfException extends RuntimeException {
    public InvalidPdfException(String message) { super(message); }
}
