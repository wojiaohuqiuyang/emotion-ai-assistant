/**
 * 我们需要在项目启动时，将你的咨询经验文档导入向量库
 未来可以扩展为从 resources 目录读取文本文件，或者从数据库加载
 */
package org.example.service;

import javax.annotation.PostConstruct;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class KnowledgeBaseInitializer {

    @Autowired
    private VectorStore vectorStore;

    @PostConstruct
    public void init() {
        // 这里硬编码一些示例知识文档，你可以替换为从文件读取或数据库加载
        List<Document> documents = new ArrayList<>();

        // 共情话术示例
        documents.add(new Document("当用户表达负面情绪时，咨询师应该先重复情绪词，表达理解，然后正常化。例如：'听起来你现在很难过，这种感受是很正常的，很多人都会经历类似的情况。'"));

        // 咨询阶段策略
        documents.add(new Document("情感咨询初期阶段：重在倾听和接纳，不要急于给建议。可以问：'你愿意和我多聊聊发生了什么吗？'"));
        documents.add(new Document("情感咨询中期阶段：帮助用户梳理问题根源。可以问：'你觉得是什么导致了你现在的感受？'"));

        // 你的真实案例（脱敏）
        documents.add(new Document("用户说'我失恋了很难受'，咨询师回应：'用一段时间来难过，说明你很认真地对待过这段感情。这种感受是很真实的，我们可以一起看看是什么让你最难放下？'"));

        // 将文档添加到向量存储
        vectorStore.add(documents);
        System.out.println("知识库初始化完成，共添加 " + documents.size() + " 条文档。");
    }
}