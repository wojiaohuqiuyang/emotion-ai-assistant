package org.example;

import org.example.dto.ChatRequest;
import org.example.dto.Message;
import org.example.dto.Result;
import org.example.service.ChatCacheService;
import org.example.service.RAGEnhancedAIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/emotion")
public class EmotionController {

    @Autowired
    private RAGEnhancedAIService ragEnhancedAIService;  // 替换为 RAG 增强服务

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChatCacheService chatCacheService;

    private String getCurrentUsername() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UserDetails) {
            return ((UserDetails) principal).getUsername();
        }
        return principal.toString();
    }

    @PostMapping("/ask")
    public Result<?> ask(@Valid @RequestBody ChatRequest request) {
        String username = getCurrentUsername();
        String question = request.getQuestion();
        String sessionId = request.getSessionId();

        // 1. 如果 sessionId 为空，生成新的 UUID
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = UUID.randomUUID().toString();
        }

        // 2. 获取用户实体（用于后续保存到数据库）
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // 3. 从 Redis 获取该会话的最近历史消息（已按时间从旧到新排序）
        List<Message> history = chatCacheService.getRecentMessages(sessionId);

        // 4. 调用 RAG 增强服务获取 AI 回复（传入历史消息）
        String answer = ragEnhancedAIService.generateResponse(user.getId().toString(), question, history);

        // 5. 构造本次对话的两条消息
        Message userMsg = new Message("user", question);
        Message aiMsg = new Message("assistant", answer);

        // 6. 存入 Redis 缓存
        chatCacheService.saveMessage(sessionId, userMsg);
        chatCacheService.saveMessage(sessionId, aiMsg);

        // 7. 保存本次问答到数据库（持久化）
        Question q = new Question();
        q.setUser(user);
        q.setSessionId(sessionId);
        q.setQuestion(question);
        q.setAnswer(answer);
        q.setCreatedAt(LocalDateTime.now());
        questionRepository.save(q);

        // 8. 返回答案和 sessionId
        Map<String, Object> data = new HashMap<>();
        data.put("answer", answer);
        data.put("sessionId", sessionId);
        return Result.success(data);
    }

    @GetMapping("/history")
    public Result<?> getHistory(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size) {
        String username = getCurrentUsername();
        try {
            List<Question> history = questionRepository.findByUser_UsernameOrderByCreatedAtDesc(username,
                    PageRequest.of(page, size, Sort.by("createdAt").descending()));
            return Result.success(history);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(500, "查询历史记录失败：" + e.getMessage());
        }
    }

    @DeleteMapping("/history/{id}")
    public Result<?> deleteHistory(@PathVariable Long id) {
        String username = getCurrentUsername();
        Question question = questionRepository.findById(id).orElse(null);
        if (question == null) {
            return Result.error(404, "记录不存在");
        }
        if (!question.getUser().getUsername().equals(username)) {
            return Result.error(403, "无权删除");
        }
        questionRepository.delete(question);
        return Result.success("删除成功");
    }
}