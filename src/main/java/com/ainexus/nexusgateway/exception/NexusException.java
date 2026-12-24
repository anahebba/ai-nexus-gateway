package com.ainexus.nexusgateway.exception;

/**
 * An error that we expect, such as a wrong key or a missing input.
 * status = the HTTP number, code = a fixed word for programs, message = text for people.
 */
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
