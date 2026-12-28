package com.agritrace.backend.service;

public class AdminProductCategoryProblem extends RuntimeException {
    private final int status;
    public AdminProductCategoryProblem(int status, String message) {
        super(message);
        this.status = status;
    }
    public int getStatus() { return status; }
}
