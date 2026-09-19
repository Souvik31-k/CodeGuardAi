package com.codeguard.backend.exception;

public class WorkSpaceCopyException extends RuntimeException {

    public WorkSpaceCopyException(String message, Exception e) {
        super(message, e);
    }

}
