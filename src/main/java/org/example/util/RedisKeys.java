package org.example.util;

public class RedisKeys {

    /**
     * 会话消息列表的 key 前缀
     * 完整 key 示例：session:messages:abc123
     */
    public static String getSessionMessagesKey(String sessionId) {
        return "session:messages:" + sessionId;
    }

    // 以后可以添加其他 key 的生成方法
}