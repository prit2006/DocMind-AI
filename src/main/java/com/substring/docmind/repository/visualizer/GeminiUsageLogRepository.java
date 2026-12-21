package com.substring.docmind.repository.visualizer;

import com.substring.docmind.entity.visualizer.GeminiUsageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GeminiUsageLogRepository extends JpaRepository<GeminiUsageLog, Long> {

    long countByUserId(Long userId);

    @Query("SELECT COALESCE(SUM(g.totalTokens), 0) FROM GeminiUsageLog g")
    long sumAllTotalTokens();

    @Query("SELECT COALESCE(SUM(g.totalTokens), 0) FROM GeminiUsageLog g WHERE g.user.id = :userId")
    long sumTotalTokensByUserId(@Param("userId") Long userId);
}
