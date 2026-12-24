package com.example.demo.shared.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(9)
public class ErrorHandlingAspect {

    private final ErrorAuditService errorAuditService;

    public ErrorHandlingAspect(ErrorAuditService errorAuditService) {
        this.errorAuditService = errorAuditService;
    }

    @Pointcut("execution(public * com.example.demo.features..service..*(..))")
    public void allPublicFeatureServiceMethods() {}

    @AfterThrowing(pointcut = "allPublicFeatureServiceMethods()", throwing = "exception")
    public void handleServiceException(JoinPoint joinPoint, Throwable exception) {
        errorAuditService.recordFailure(joinPoint.getSignature().toShortString(), exception);
    }
}
