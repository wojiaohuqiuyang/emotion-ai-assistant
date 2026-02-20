package org.example.service;

import org.example.AliyunAIService;
import org.example.dto.Message;
import org.example.util.EmotionDetector;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RAGEnhancedAIService {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private EmotionDetector emotionDetector;

    @Autowired
    private AliyunAIService aliyunAIService;  // 用于调用 AI

    private final int topK = 5;

    /**
     * 生成增强后的 AI 回复
     * @param userId    用户ID（可用于个性化检索，当前未使用）
     * @param question  用户当前问题
     * @param history   历史消息列表（按时间顺序，user/assistant 交替）
     * @return AI 回复
     */
    public String generateResponse(String userId, String question, List<Message> history) {
        // 1. 情绪识别
        EmotionDetector.EmotionType emotion = emotionDetector.detect(question);

        // 2. 检索相关知识（使用当前问题）
        SearchRequest request = SearchRequest.query(question).withTopK(topK);
        List<Document> relevantDocs = vectorStore.similaritySearch(request);

        // 3. 构建增强的 Prompt（包含历史对话和知识）
        String prompt = buildPrompt(question, emotion, history, relevantDocs);

        // 4. 调用阿里云 AI
        return aliyunAIService.callAliyun(prompt);
    }

    private String buildPrompt(String question, EmotionDetector.EmotionType emotion,
                               List<Message> history, List<Document> docs) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位经验丰富、温暖共情的情感咨询师。请根据以下对话历史和参考资料，用专业且有人情味的语气回答用户的问题。\n\n");

        // 添加历史对话
        if (!history.isEmpty()) {
            sb.append("对话历史：\n");
            for (Message msg : history) {
                String role = msg.getRole().equals("user") ? "用户" : "咨询师";
                sb.append(role).append("：").append(msg.getContent()).append("\n");
            }
            sb.append("\n");
        }

        // 添加参考资料
        if (!docs.isEmpty()) {
            sb.append("参考资料（你可以借鉴这些话术和原则）：\n");
            for (Document doc : docs) {
                sb.append("- ").append(doc.getContent()).append("\n");
            }
            sb.append("\n");
        }

        // 根据情绪调整风格提示
        switch (emotion) {
            case SAD:
                sb.append("用户现在情绪低落，请你用温柔、充满理解的语言，先表达共情再引导表达。\n");
                break;
            case ANGRY:
                sb.append("用户现在感到愤怒，请你用平和、不评判的语言，先接纳情绪再帮助梳理。\n");
                break;
            case ANXIOUS:
                sb.append("用户现在很焦虑，请你用稳定、给予安全感的语言，先缓解焦虑再提供建议。\n");
                break;
            default:
                sb.append("请你用温暖、开放的语言，像朋友一样倾听和回应。\n");
        }

        sb.append("\n用户当前问题：").append(question);
        sb.append("\n\n你的回答：");
        return sb.toString();
    }
}