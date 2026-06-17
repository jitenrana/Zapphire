package com.zaphire2.jobservice.exception;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class JobNotFoundException extends RuntimeException {
    public JobNotFoundException(String message) {
        super(message);
        log.error("JobNotFoundException: {}", message);
    }
}