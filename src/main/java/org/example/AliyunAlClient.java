package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.dto.Message;  // 导入我们自定义的 Message 类
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * 阿里云百炼 API 客户端，封装 HTTP 调用细节
 * 支持单轮和多轮对话
 */
@Component
public class AliyunAlClient {
    private static final Logger logger = LoggerFactory.getLogger(AliyunAlClient.class);
    private final String apiKey;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // 阿里云百炼 API 地址（通义千问模型）
    private static final String API_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation";

    public AliyunAlClient(@Value("${aliyun.api.key}") String apiKey, ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.objectMapper = objectMapper;
        this.restTemplate = new RestTemplate();
    }

    /**
     * 单轮对话（已过时，建议使用 {@link #chat(List)} 方法以支持多轮对话）
     * @param userMessage 用户输入的问题
     * @return AI 的回复内容
     */
    @Deprecated
    public String call(String userMessage) {
        // 将单条消息转换为消息列表
        List<Message> messages = Collections.singletonList(new Message("user", userMessage));
        return chat(messages);
    }

    /**
     * 多轮对话，支持上下文
     * @param messages 完整的消息列表（包含系统提示、历史对话和当前问题）
     * @return AI 的回复内容
     */
    public String chat(List<Message> messages) {
        // 构建请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        // 构建请求体
        Map<String, Object> requestBody = buildRequestBody(messages);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            long start = System.currentTimeMillis();
            ResponseEntity<String> response = restTemplate.exchange(API_URL, HttpMethod.POST, entity, String.class);
            long duration = System.currentTimeMillis() - start;
            logger.info("AI 调用成功，耗时：{}ms", duration);
            return extractAIResponse(response.getBody());
        } catch (Exception e) {
            logger.error("调用阿里云API异常", e);
            return "抱歉，我现在无法思考，请稍后再试。";
        }
    }

    /**
     * 根据消息列表构建阿里云百炼 API 的请求体
     * @param messages 消息列表（每个消息包含 role 和 content）
     * @return 符合 API 规范的请求体 Map
     */
    private Map<String, Object> buildRequestBody(List<Message> messages) {
        Map<String, Object> requestBody = new HashMap<>();
        // 指定模型，这里使用通义千问 Turbo，可根据需要调整
        requestBody.put("model", "qwen-turbo");

        // 构建 input 部分
        Map<String, Object> input = new HashMap<>();
        List<Map<String, String>> messageList = new ArrayList<>();

        for (Message msg : messages) {
            Map<String, String> messageMap = new HashMap<>();
            messageMap.put("role", msg.getRole());
            messageMap.put("content", msg.getContent());
            messageList.add(messageMap);
        }
        input.put("messages", messageList);
        requestBody.put("input", input);

        // 可选：添加其他参数，如 temperature、top_p 等
        // Map<String, Object> parameters = new HashMap<>();
        // parameters.put("temperature", 0.8);
        // requestBody.put("parameters", parameters);

        return requestBody;
    }

    /**
     * 从 API 返回的 JSON 中提取 AI 回复文本
     * @param responseJson API 返回的 JSON 字符串
     * @return 提取的文本，如果失败则返回默认错误信息
     */
    private String extractAIResponse(String responseJson) {
        try {
            JsonNode root = objectMapper.readTree(responseJson);
            // 阿里云百炼返回格式：{ "output": { "text": "..." } }
            return root.path("output").path("text").asText("未获取到回复");
        } catch (Exception e) {
            logger.error("解析AI响应失败", e);
            return "抱歉，我现在无法思考，请稍后再试。";
        }
    }
}