package org.example;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    // 根据用户名查询所有对话，按时间倒序（最新在前）
    List<Question> findByUser_UsernameOrderByCreatedAtDesc(String username, Pageable pageable);

    // 根据用户ID查询（如果需要）
    List<Question> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    // 根据用户和会话ID查询，按时间正序
    List<Question> findByUserAndSessionIdOrderByCreatedAtAsc(User user, String sessionId);
    
}