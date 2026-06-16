package com.zaphire2.applicationservice.exception;

public class JobNotOpenException extends RuntimeException {
    public JobNotOpenException(String message) {
        super(message);
    }
}