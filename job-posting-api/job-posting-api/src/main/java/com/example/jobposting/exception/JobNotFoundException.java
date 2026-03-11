package com.example.jobposting.exception;

public class JobNotFoundException extends RuntimeException {

    public JobNotFoundException(String id) {
        super("Job posting not found with id: " + id);
    }
}

