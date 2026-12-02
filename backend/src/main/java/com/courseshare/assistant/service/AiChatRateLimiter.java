package com.courseshare.assistant.service;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI对话限流工具类
 * 滑动窗口限流，按用户ID控制AI调用频次，防止短时间大量请求调用大模型
 */
@Component
public class AiChatRateLimiter {

    // 窗口内最大请求次数：单个用户10分钟最多20次AI对话
    private static final int LIMIT = 20;
    // 限流时间窗口：10分钟
    private static final Duration WINDOW = Duration.ofMinutes(10);
    // key：用户ID；value：保存该用户每次请求的时间戳队列
    private final Map<Long, ArrayDeque<Instant>> requests = new ConcurrentHashMap<>();

    /**
     * 判断当前用户是否可以发起AI对话请求
     * @param userId 当前登录用户ID
     * @return true=允许请求；false=触发限流，拒绝请求
     */
    public boolean allow(Long userId) {
        // 计算窗口起始时间：当前时间往前推10分钟，早于这个时间的记录都过期
        Instant cutoff = Instant.now().minus(WINDOW);
        // 如果该用户还没有队列，则新建一个队列存入map
        ArrayDeque<Instant> queue = requests.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        // 对该用户的队列加锁，保证多线程操作队列安全
        synchronized (queue) {
            // 清理队列头部所有已经过期的请求记录
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
                queue.removeFirst();
            }
            // 清理后，如果剩余请求数量达到上限，拒绝访问
            if (queue.size() >= LIMIT) {
                return false;
            }
            // 把本次请求的时间戳加入队尾
            queue.addLast(Instant.now());
            return true;
        }
    }
}
