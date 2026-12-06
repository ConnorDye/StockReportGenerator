package com.connor.stockreportgenerator.error;

import java.util.UUID;

public class JobNotFoundException extends RuntimeException {
    public JobNotFoundException(UUID id) { super("No report job found with id " + id); }
}
