package com.aicte.smartverify.document.exception;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

@Getter
public class DocumentValidationException extends RuntimeException {

    private final HttpStatusCode status;

    public DocumentValidationException(HttpStatusCode status, String message) {
        super(message);
        this.status = status;
    }
}
