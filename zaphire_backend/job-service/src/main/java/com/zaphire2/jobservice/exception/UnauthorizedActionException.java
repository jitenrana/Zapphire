package com.zaphire2.jobservice.exception;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UnauthorizedActionException extends RuntimeException {
    public UnauthorizedActionException(String message) {
        super(message);
        log.error("UnauthorizedActionException: {}", message);
    }
}