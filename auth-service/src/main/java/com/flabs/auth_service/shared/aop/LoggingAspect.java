package com.flabs.auth_service.shared.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Collectors;

@Aspect
@Component
public class LoggingAspect {

    private static final int MAX_ARG_LENGTH = 300;
    private static final Set<String> SENSITIVE_PARAMS = Set.of("password", "secret", "token", "key", "credential");

    @Around("execution(* com.flabs.auth_service..*.*(..)) && !within(com.flabs.auth_service.shared.aop.*) && !within(*..mapper.*) && !within(*..converter.*) && !within(*..handler.*) && !within(*..creator.*)")
    public Object log(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature sig = (MethodSignature) pjp.getSignature();
        Logger log = LoggerFactory.getLogger(pjp.getTarget().getClass());

        if (!log.isDebugEnabled()) return pjp.proceed();

        String method = sig.getDeclaringType().getSimpleName() + "." + sig.getName();
        log.debug("→ {}({})", method, formatArgs(sig.getParameterNames(), pjp.getArgs()));

        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();
            log.debug("← {}() [{}ms]", method, System.currentTimeMillis() - start);
            return result;
        } catch (Exception ex) {
            log.error("✗ {}() [{}ms] {} : {}", method, System.currentTimeMillis() - start,
                    ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }
    }

    private String formatArgs(String[] names, Object[] args) {
        if (args == null || args.length == 0) return "";
        return IntStream.range(0, args.length)
                .mapToObj((i) -> {
                    Object arg = args[i];
                    String name = (names != null && i < names.length) ? names[i] : "arg" + i;
                    if (isSensitive(name) || isSensitive(arg)) return name + "=***";
                    String value = arg == null ? "null" : arg.toString();
                    return name + "=" + (value.length() > MAX_ARG_LENGTH ? value.substring(0, MAX_ARG_LENGTH) + "…" : value);
                })
                .collect(Collectors.joining(", "));
    }

    private boolean isSensitive(String name) {
        String lower = name.toLowerCase();
        return SENSITIVE_PARAMS.stream().anyMatch(lower::contains);
    }

    private boolean isSensitive(Object arg) {
        if (arg == null) return false;
        String className = arg.getClass().getSimpleName().toLowerCase();
        if (SENSITIVE_PARAMS.stream().anyMatch(className::contains)) return true;
        String value = arg.toString().toLowerCase();
        return SENSITIVE_PARAMS.stream().anyMatch(value::contains);
    }
}
