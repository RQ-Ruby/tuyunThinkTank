package com.rq.tuyunthinktank.aop;

import com.rq.tuyunthinktank.annotation.RateLimiter;
import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.concurrent.TimeUnit;

/** 简易 IP 限流切面；Redis 不可用时放行请求，避免限流设施拖垮业务。 */
@Slf4j
@Aspect
@Component
public class RateLimiterAspect {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private TuyunProperties tuyunProperties;

    @Around("@annotation(rateLimiter)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, RateLimiter rateLimiter) throws Throwable {
        String key = rateLimiter.key();
        int time = rateLimiter.time() > 0 ? rateLimiter.time() : tuyunProperties.getRateLimit().getWindowSeconds();
        int count = rateLimiter.count() > 0 ? rateLimiter.count() : tuyunProperties.getRateLimit().getCount();

        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        String ipAddr = request.getRemoteAddr();
        String redisKey = "rate_limit:" + key + ":" + ipAddr;

        Long increment;
        try {
            increment = stringRedisTemplate.opsForValue().increment(redisKey);
            if (increment != null && increment == 1) {
                stringRedisTemplate.expire(redisKey, time, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            log.warn("限流服务暂不可用，本次请求放行，key={}，error={}", redisKey, e.getMessage());
            return joinPoint.proceed();
        }

        if (increment != null && increment > count) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请求过于频繁，请稍后再试");
        }
        return joinPoint.proceed();
    }
}