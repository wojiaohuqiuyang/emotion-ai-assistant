package org.example.service; // 封装缓存操作

import org.example.util.RedisKeys;
import org.example.dto.Message; // 假设你的 Message 实体类在这里
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class ChatCacheService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // 保留最近的消息数量
    private static final int MAX_HISTORY = 10;
    // 缓存过期时间（小时）
    private static final long EXPIRE_HOURS = 1;

    /**
     * 保存一条消息到缓存
     */
    public void saveMessage(String sessionId, Message message) {
        String key = RedisKeys.getSessionMessagesKey(sessionId);
        // 左推（最新消息在左边）
        redisTemplate.opsForList().leftPush(key, message);
        // 裁剪列表，只保留最近 MAX_HISTORY 条
        redisTemplate.opsForList().trim(key, 0, MAX_HISTORY - 1);
        // 设置过期时间
        redisTemplate.expire(key, EXPIRE_HOURS, TimeUnit.HOURS);
    }

    /**
     * 获取会话的最近消息列表（从旧到新，方便拼接到 prompt）
     */
    public List<Message> getRecentMessages(String sessionId) {
        String key = RedisKeys.getSessionMessagesKey(sessionId);
        // 范围查询：0 到 -1 表示全部
        List<Object> objects = redisTemplate.opsForList().range(key, 0, -1);
        if (objects == null || objects.isEmpty()) {
            return List.of();
        }
        // 因为左推导致列表顺序是新的在左边，我们需要从旧到新（反转）
        List<Message> messages = objects.stream()
                .map(obj -> (Message) obj)
                .collect(Collectors.toList());
        // 反转列表（如果 Java 版本低于 21，可以用 Collections.reverse(messages)）
        java.util.Collections.reverse(messages);
        return messages;
    }
}