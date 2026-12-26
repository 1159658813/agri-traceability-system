package com.agritrace.backend.service;

public class TracePhotoProblem extends RuntimeException {
    private final int status;

    public TracePhotoProblem(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
