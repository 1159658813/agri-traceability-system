package com.agritrace.backend.service;

public class AdminNoticeProblem extends RuntimeException {
    private final int status;

    public AdminNoticeProblem(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() { return status; }
}
