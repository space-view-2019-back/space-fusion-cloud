package com.sf.core.exception;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MarkDataException extends RuntimeException {
    public MarkDataException(String message) {
        super(message);
        log.error(message);
    }

    public MarkDataException(String message, Throwable cause) {
        super(message);
        log.error(message, cause);
    }

}
