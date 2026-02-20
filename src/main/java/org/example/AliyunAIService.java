package org.example;

import org.example.dto.ChatRequest;
import org.example.dto.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;  // 导入 LocalDateTime
import java.util.Collections;
import java.util.List;

@Service
public class AliyunAIService {

    @Autowired
    private AliyunAlClient aliyunAlClient;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * 处理多轮对话：根据消息列表调用 AI，并保存问答记录
     *
     * @param username  当前用户名
     * @param sessionId 会话ID
     * @param question  用户本次提问的原始文本
     * @param messages  完整的消息列表
     * @return AI 的回复内容
     */
    @Transactional
    public String chat(String username, String sessionId, String question, List<Message> messages) {
        // 1. 获取用户实体
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // 2. 调用 AI 服务
        String answer = aliyunAlClient.chat(messages);

        // 3. 保存本次问答到数据库
        Question q = new Question();
        q.setUser(user);
        q.setSessionId(sessionId);
        q.setQuestion(question);
        q.setAnswer(answer);
        q.setCreatedAt(LocalDateTime.now());  // 根据实体类型调整

        questionRepository.save(q);

        // 4. 返回 AI 回复
        return answer;
    }
    /**
     * 新增方法：用于 RAG 增强后的单次调用，只返回 AI 回复，不保存记录
     * @param prompt 增强后的完整 Prompt
     * @return AI 回复
     */
    public String callAliyun(String prompt) {
        // 构造一个用户消息
        Message userMessage = new Message();
        userMessage.setRole("user");
        userMessage.setContent(prompt);
        List<Message> messages = Collections.singletonList(userMessage);

        // 调用阿里云客户端
        return aliyunAlClient.chat(messages);
    }
}