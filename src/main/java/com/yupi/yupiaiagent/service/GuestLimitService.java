package com.yupi.yupiaiagent.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 游客体验次数限制：每个游客只能免费问 1 次，超过后提示登录/注册
 */
@Service
public class GuestLimitService {

    private static final int MAX_FREE_MESSAGES = 1;
    private final ConcurrentHashMap<String, AtomicInteger> guestCounts = new ConcurrentHashMap<>();

    /**
     * @return true = 允许本次请求，false = 次数已用完
     */
    public boolean tryAcquire(String guestId) {
        AtomicInteger count = guestCounts.computeIfAbsent(guestId, k -> new AtomicInteger(0));
        return count.incrementAndGet() <= MAX_FREE_MESSAGES;
    }
}