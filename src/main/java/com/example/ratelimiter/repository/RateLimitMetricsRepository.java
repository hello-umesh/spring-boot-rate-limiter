package com.example.ratelimiter.repository;

import com.example.ratelimiter.entity.RateLimitMetrics;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RateLimitMetricsRepository extends JpaRepository<RateLimitMetrics, Long> {
    
    List<RateLimitMetrics> findByRuleIdOrderByTimestampDesc(Long ruleId);
    
    List<RateLimitMetrics> findByClientIdOrderByTimestampDesc(String clientId);
    
    List<RateLimitMetrics> findByRuleIdAndClientIdOrderByTimestampDesc(Long ruleId, String clientId);
    
    List<RateLimitMetrics> findByTimestampBetweenOrderByTimestampDesc(LocalDateTime start, LocalDateTime end);
    
    Optional<RateLimitMetrics> findTopByRuleIdAndClientIdOrderByTimestampDesc(Long ruleId, String clientId);
    
    @Query("SELECT SUM(m.totalRequests) FROM RateLimitMetrics m WHERE m.ruleId = :ruleId AND m.timestamp >= :since")
    Long getTotalRequestsByRuleSince(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Query("SELECT SUM(m.allowedRequests) FROM RateLimitMetrics m WHERE m.ruleId = :ruleId AND m.timestamp >= :since")
    Long getAllowedRequestsByRuleSince(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Query("SELECT SUM(m.blockedRequests) FROM RateLimitMetrics m WHERE m.ruleId = :ruleId AND m.timestamp >= :since")
    Long getBlockedRequestsByRuleSince(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Query("SELECT AVG(m.utilizationPercentage) FROM RateLimitMetrics m WHERE m.ruleId = :ruleId AND m.timestamp >= :since")
    Double getAverageUtilizationByRuleSince(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Query("SELECT m.clientId, SUM(m.totalRequests) as totalRequests FROM RateLimitMetrics m " +
           "WHERE m.timestamp >= :since GROUP BY m.clientId ORDER BY totalRequests DESC")
    List<Object[]> getTopClientsBySince(@Param("since") LocalDateTime since);
    
    @Query("SELECT m.ruleId, SUM(m.totalRequests) as totalRequests FROM RateLimitMetrics m " +
           "WHERE m.timestamp >= :since GROUP BY m.ruleId ORDER BY totalRequests DESC")
    List<Object[]> getTopRulesBySince(@Param("since") LocalDateTime since);
    
    @Query("SELECT DATE(m.timestamp) as date, SUM(m.totalRequests) as totalRequests, " +
           "SUM(m.allowedRequests) as allowedRequests, SUM(m.blockedRequests) as blockedRequests " +
           "FROM RateLimitMetrics m WHERE m.timestamp >= :since " +
           "GROUP BY DATE(m.timestamp) ORDER BY date")
    List<Object[]> getDailyMetricsSummary(@Param("since") LocalDateTime since);
    
    @Query("SELECT HOUR(m.timestamp) as hour, SUM(m.totalRequests) as totalRequests, " +
           "SUM(m.allowedRequests) as allowedRequests, SUM(m.blockedRequests) as blockedRequests " +
           "FROM RateLimitMetrics m WHERE m.timestamp >= :since " +
           "GROUP BY HOUR(m.timestamp) ORDER BY hour")
    List<Object[]> getHourlyMetricsSummary(@Param("since") LocalDateTime since);
    
    @Query("SELECT MAX(m.peakRequestsPerSecond) FROM RateLimitMetrics m WHERE m.ruleId = :ruleId AND m.timestamp >= :since")
    Long getPeakRequestsPerSecondByRuleSince(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Query("SELECT AVG(m.averageResponseTime) FROM RateLimitMetrics m WHERE m.ruleId = :ruleId AND m.timestamp >= :since")
    Double getAverageResponseTimeByRuleSince(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Modifying
    @Transactional
    @Query("DELETE FROM RateLimitMetrics m WHERE m.timestamp < :timestamp")
    int deleteByTimestampBefore(@Param("timestamp") LocalDateTime timestamp);
    
    @Query("SELECT COUNT(DISTINCT m.clientId) FROM RateLimitMetrics m WHERE m.timestamp >= :since")
    Long countUniqueClientsSince(@Param("since") LocalDateTime since);
    
    @Query("SELECT COUNT(DISTINCT m.ruleId) FROM RateLimitMetrics m WHERE m.timestamp >= :since")
    Long countActiveRulesSince(@Param("since") LocalDateTime since);
    
    // Additional methods for MetricsController
    Page<RateLimitMetrics> findByRuleId(Long ruleId, Pageable pageable);
    
    Page<RateLimitMetrics> findByClientId(String clientId, Pageable pageable);
    
    Page<RateLimitMetrics> findByRuleIdAndTimestampBetween(Long ruleId, LocalDateTime since, LocalDateTime until, Pageable pageable);
    
    Page<RateLimitMetrics> findByRuleIdAndTimestampAfter(Long ruleId, LocalDateTime since, Pageable pageable);
    
    Page<RateLimitMetrics> findByClientIdAndTimestampAfter(String clientId, LocalDateTime since, Pageable pageable);
    
    Long countByTimestampAfter(LocalDateTime timestamp);
    
    @Query("SELECT SUM(m.allowedRequests) FROM RateLimitMetrics m WHERE m.timestamp >= :since")
    Long sumAllowedRequestsSince(@Param("since") LocalDateTime since);
    
    @Query("SELECT SUM(m.blockedRequests) FROM RateLimitMetrics m WHERE m.timestamp >= :since")
    Long sumBlockedRequestsSince(@Param("since") LocalDateTime since);
}