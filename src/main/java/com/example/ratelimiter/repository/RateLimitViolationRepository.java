package com.example.ratelimiter.repository;

import com.example.ratelimiter.entity.RateLimitViolation;
import com.example.ratelimiter.enums.RateLimitScope;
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

@Repository
public interface RateLimitViolationRepository extends JpaRepository<RateLimitViolation, Long> {
    
    List<RateLimitViolation> findByClientIdOrderByTimestampDesc(String clientId);
    
    Page<RateLimitViolation> findByClientIdOrderByTimestampDesc(String clientId, Pageable pageable);
    
    List<RateLimitViolation> findByRuleIdOrderByTimestampDesc(Long ruleId);
    
    List<RateLimitViolation> findByTimestampBetweenOrderByTimestampDesc(LocalDateTime start, LocalDateTime end);
    
    @Query("SELECT COUNT(v) FROM RateLimitViolation v WHERE v.clientId = :clientId AND v.timestamp >= :since")
    Long countByClientIdAndTimestampAfter(@Param("clientId") String clientId, @Param("since") LocalDateTime since);
    
    @Query("SELECT COUNT(v) FROM RateLimitViolation v WHERE v.ruleId = :ruleId AND v.timestamp >= :since")
    Long countByRuleIdAndTimestampAfter(@Param("ruleId") Long ruleId, @Param("since") LocalDateTime since);
    
    @Query("SELECT v.clientId, COUNT(v) as violationCount FROM RateLimitViolation v " +
           "WHERE v.timestamp >= :since GROUP BY v.clientId ORDER BY violationCount DESC")
    List<Object[]> findTopViolatorsSince(@Param("since") LocalDateTime since, Pageable pageable);
    
    @Query("SELECT v.endpoint, COUNT(v) as violationCount FROM RateLimitViolation v " +
           "WHERE v.timestamp >= :since GROUP BY v.endpoint ORDER BY violationCount DESC")
    List<Object[]> findTopViolatedEndpointsSince(@Param("since") LocalDateTime since, Pageable pageable);
    
    @Query("SELECT DATE(v.timestamp) as date, COUNT(v) as count FROM RateLimitViolation v " +
           "WHERE v.timestamp >= :since GROUP BY DATE(v.timestamp) ORDER BY date")
    List<Object[]> getDailyViolationStats(@Param("since") LocalDateTime since);
    
    @Query("SELECT HOUR(v.timestamp) as hour, COUNT(v) as count FROM RateLimitViolation v " +
           "WHERE v.timestamp >= :since GROUP BY HOUR(v.timestamp) ORDER BY hour")
    List<Object[]> getHourlyViolationStats(@Param("since") LocalDateTime since);
    
    @Query("SELECT v.scope, COUNT(v) as count FROM RateLimitViolation v " +
           "WHERE v.timestamp >= :since GROUP BY v.scope ORDER BY count DESC")
    List<Object[]> getViolationsByScope(@Param("since") LocalDateTime since);
    
    @Query("SELECT v.algorithm, COUNT(v) as count FROM RateLimitViolation v " +
           "WHERE v.timestamp >= :since GROUP BY v.algorithm ORDER BY count DESC")
    List<Object[]> getViolationsByAlgorithm(@Param("since") LocalDateTime since);
    
    @Modifying
    @Transactional
    @Query("DELETE FROM RateLimitViolation v WHERE v.timestamp < :timestamp")
    int deleteByTimestampBefore(@Param("timestamp") LocalDateTime timestamp);
    
    @Query("SELECT COUNT(v) FROM RateLimitViolation v WHERE v.timestamp >= :since")
    Long countViolationsSince(@Param("since") LocalDateTime since);
    
    // Additional methods for MetricsController
    Page<RateLimitViolation> findByRuleId(Long ruleId, Pageable pageable);
    
    Page<RateLimitViolation> findByIpAddress(String ipAddress, Pageable pageable);
    
    Page<RateLimitViolation> findByTimestampAfter(LocalDateTime timestamp, Pageable pageable);
    
    Page<RateLimitViolation> findByRuleIdAndTimestampAfter(Long ruleId, LocalDateTime timestamp, Pageable pageable);
    
    Page<RateLimitViolation> findByIpAddressAndTimestampAfter(String ipAddress, LocalDateTime timestamp, Pageable pageable);
    
    Long countByTimestampAfter(LocalDateTime timestamp);
    
    @Query("SELECT v.ruleId, COUNT(v) FROM RateLimitViolation v WHERE v.timestamp > :since GROUP BY v.ruleId ORDER BY COUNT(v) DESC")
    List<Object[]> findTopViolatedRulesSince(@Param("since") LocalDateTime since, Pageable pageable);
    
    @Query("SELECT v.ipAddress, COUNT(v) FROM RateLimitViolation v WHERE v.timestamp > :since GROUP BY v.ipAddress ORDER BY COUNT(v) DESC")
    List<Object[]> findTopViolatingIPsSince(@Param("since") LocalDateTime since, Pageable pageable);
    
    List<RateLimitViolation> findByIpAddressAndTimestampBetween(String ipAddress, LocalDateTime start, LocalDateTime end);
    
    List<RateLimitViolation> findByEndpointAndTimestampBetween(String endpoint, LocalDateTime start, LocalDateTime end);
}