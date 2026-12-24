package com.example.demo;

import com.example.demo.features.notes.dto.NoteDTO;
import com.example.demo.features.notes.service.NoteUseCase;
import com.example.demo.shared.aop.ErrorAuditService;
import com.example.demo.shared.aop.ErrorHandlingAspect;
import com.example.demo.shared.aop.LoggingAspect;
import com.example.demo.shared.error.NoteNotFoundException;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.Order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
final class AspectComplianceTest {

    @Autowired
    private NoteUseCase noteUseCase;

    @Test
    void aop5_loggingAspectExecutesBeforeErrorHandlingAspect() {
        int loggingOrder = LoggingAspect.class.getAnnotation(Order.class).value();
        int errorOrder = ErrorHandlingAspect.class.getAnnotation(Order.class).value();
        assertTrue(loggingOrder < errorOrder, "LoggingAspect (8) must precede ErrorHandlingAspect (9)");
    }

    @Test
    void aop8_unitTestAdviceInIsolation() throws Throwable {
        LoggingAspect loggingAspect = new LoggingAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(pjp.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("NoteService.getNotes(..)");
        when(pjp.proceed()).thenReturn("ok");

        assertEquals("ok", loggingAspect.logServiceExecution(pjp));
        verify(pjp, times(1)).proceed();

        ErrorAuditService auditService = mock(ErrorAuditService.class);
        ErrorHandlingAspect errorAspect = new ErrorHandlingAspect(auditService);
        JoinPoint jp = mock(JoinPoint.class);
        when(jp.getSignature()).thenReturn(signature);
        RuntimeException failure = new RuntimeException("boom");

        errorAspect.handleServiceException(jp, failure);
        verify(auditService, times(1)).recordFailure("NoteService.getNotes(..)", failure);
    }

    @Test
    void aop8_integrationTestWeavingActivatesOnServiceBean() {
        var created = noteUseCase.createNote(new NoteDTO(null, "AOP Test", "Body", null, null, null, null, null));
        assertNotNull(created.id());
        assertThrows(NoteNotFoundException.class, () -> noteUseCase.getNoteById(999_999L));
    }
}
