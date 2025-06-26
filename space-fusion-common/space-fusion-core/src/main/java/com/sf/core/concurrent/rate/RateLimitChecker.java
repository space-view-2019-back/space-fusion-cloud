package com.sf.core.concurrent.rate;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Slf4j
@Component
public class RateLimitChecker {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 限制次数（可用于防止重复提交）
     * @param key
     * @param maxValue
     * @param secondExpire
     * @return
     */
    public boolean limitTimes(String key, Long maxValue, Long secondExpire) {
        key = "rateLimitTimes:" + key;
        String luaScript =
                "local current = redis.call('incr', KEYS[1])\n" +
                        "if current == 1 then\n" +
                        "    redis.call('expire', KEYS[1], ARGV[1])\n" +
                        "end\n" +
                        "return current";
        Long value = redisTemplate.execute(
                new DefaultRedisScript<>(luaScript, Long.class),
                Collections.singletonList(key),
                secondExpire
        );
        log.info("limitTimes key: {}, value: {}", key, value);
        return value <= maxValue;
    }

    /**
     * 防止重复提交，入参包含request和用户id
     */
    public boolean limitRepeatSubmit(HttpServletRequest request, Long userId, Long secondExpire) {
        // 获取访问全路径
        String requestPath = request.getRequestURI();
        String key = "rateLimitRepeatSubmit:" + requestPath + ":" + userId;
        return limitTimes(key, 1L, secondExpire);
    }
}
