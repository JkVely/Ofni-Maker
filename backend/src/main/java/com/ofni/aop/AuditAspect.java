package com.ofni.aop;

import com.ofni.config.MDCCorrelationId;
import com.ofni.security.UserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;

@Aspect
@Component
@Slf4j
public class AuditAspect {

    @Pointcut("within(com.ofni.controller..*)")
    public void controllerLayer() {}

    @Around("controllerLayer()")
    public Object logControllerCall(ProceedingJoinPoint joinPoint) throws Throwable {
        var attributes = RequestContextHolder.getRequestAttributes();
        var method = "";
        var path = "";
        if (attributes instanceof ServletRequestAttributes sra) {
            var request = sra.getRequest();
            method = request.getMethod();
            path = request.getRequestURI();
        }

        String userId = "anonymous";
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            userId = principal.userId().toString();
        }

        var correlationId = MDCCorrelationId.get();
        var start = System.currentTimeMillis();

        try {
            log.info(
                "API_CALL correlationId={} userId={} method={} path={} args={}",
                correlationId, userId, method, path, Arrays.toString(joinPoint.getArgs())
            );
            var result = joinPoint.proceed();
            var duration = System.currentTimeMillis() - start;
            log.info(
                "API_RESPONSE correlationId={} userId={} method={} path={} durationMs={}",
                correlationId, userId, method, path, duration
            );
            return result;
        } catch (Throwable ex) {
            var duration = System.currentTimeMillis() - start;
            log.error(
                "API_ERROR correlationId={} userId={} method={} path={} durationMs={} error={}",
                correlationId, userId, method, path, duration, ex.getMessage()
            );
            throw ex;
        }
    }
}
