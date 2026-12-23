package com.aicte.smartverify.extraction.service;

/** A failure whose message is safe to store and show to users. */
public class ExtractionException extends RuntimeException {

    public ExtractionException(String message) {
        super(message);
    }

    public ExtractionException(String message, Throwable cause) {
        super(message, cause);
    }
}
