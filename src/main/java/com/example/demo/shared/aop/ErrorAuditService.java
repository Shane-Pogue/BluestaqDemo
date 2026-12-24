package com.example.demo.shared.aop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ErrorAuditService {

    private static final Logger log = LoggerFactory.getLogger(ErrorAuditService.class);

    public void recordFailure(String methodSignature, Throwable exception) {
        log.error("Service failure in {}: {} - {}", methodSignature, exception.getClass().getSimpleName(), exception.getMessage());
    }
}
