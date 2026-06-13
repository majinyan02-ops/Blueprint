package com.vibecoding.exception;

import com.vibecoding.model.vo.Result;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理限流异常
     */
    @ExceptionHandler(RequestNotPermitted.class)
    public Result<Void> handleRateLimitException(RequestNotPermitted e) {
        log.warn("Rate limit exceeded: {}", e.getMessage());
        return Result.error(429, "请求过于频繁，请稍后再试（限流保护）");
    }

    /**
     * 处理熔断异常
     */
    @ExceptionHandler(CallNotPermittedException.class)
    public Result<Void> handleCircuitBreakerException(CallNotPermittedException e) {
        log.warn("Circuit breaker open: {}", e.getMessage());
        return Result.error(503, "AI 服务暂时不可用，请稍后再试（熔断保护）");
    }

    /**
     * 处理运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public Result<Void> handleRuntimeException(RuntimeException e) {
        log.error("Runtime exception: {}", e.getMessage(), e);
        return Result.error(500, e.getMessage());
    }

    /**
     * 处理其他异常
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("Unexpected exception: {}", e.getMessage(), e);
        return Result.error(500, "系统内部错误，请稍后重试");
    }
}
