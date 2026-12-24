package com.example.demo.shared.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(8)
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Pointcut("execution(public * com.example.demo.features..service..*(..))")
    public void allPublicFeatureServiceMethods() {}

    // AOP-4 justification: (b) return value / execution duration measurement across target completion
    @Around("allPublicFeatureServiceMethods()")
    public Object logServiceExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        long startMillis = System.currentTimeMillis();
        String signature = joinPoint.getSignature().toShortString();
        Object result = joinPoint.proceed();
        log.info("Completed {} in {} ms", signature, System.currentTimeMillis() - startMillis);
        return result;
    }
}
