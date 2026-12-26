package com.agritrace.backend.service;

public class AdminLogisticsProblem extends RuntimeException {
    private final int status;

    public AdminLogisticsProblem(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
