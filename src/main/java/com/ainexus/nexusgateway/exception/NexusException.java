package com.ainexus.nexusgateway.exception;

public class NexusException extends RuntimeException {
    private final int status;
    private final String code;

    public NexusException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() { return status; }
    public String getCode() { return code; }
}