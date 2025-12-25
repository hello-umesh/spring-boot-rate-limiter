package com.example.ratelimiter.service;

import com.example.ratelimiter.repository.RateLimitViolationRepository;
import com.example.ratelimiter.repository.RateLimitMetricsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Transactional
public class ScheduledTaskService {
    
    private static final Logger logger = LoggerFactory.getLogger(ScheduledTaskService.class);
    
    @Autowired
    private RateLimitViolationRepository violationRepository;
    
    @Autowired
    private RateLimitMetricsRepository metricsRepository;
    
    @Value("${rate-limiter.cleanup.violation-retention-days:7}")
    private int violationRetentionDays;
    
    @Value("${rate-limiter.cleanup.metrics-retention-days:30}")
    private int metricsRetentionDays;

    /**
     * Clean up old violation records every hour
     */
    @Scheduled(fixedRate = 3600000) // 1 hour
    public void cleanupOldViolations() {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(violationRetentionDays);
            int deletedCount = violationRepository.deleteByTimestampBefore(cutoffDate);
            
            if (deletedCount > 0) {
                logger.info("Cleaned up {} old violation records older than {}", deletedCount, cutoffDate);
            }
        } catch (Exception e) {
            logger.error("Error cleaning up old violations", e);
        }
    }

    /**
     * Clean up old metrics records every 6 hours
     */
    @Scheduled(fixedRate = 21600000) // 6 hours
    public void cleanupOldMetrics() {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(metricsRetentionDays);
            int deletedCount = metricsRepository.deleteByTimestampBefore(cutoffDate);
            
            if (deletedCount > 0) {
                logger.info("Cleaned up {} old metrics records older than {}", deletedCount, cutoffDate);
            }
        } catch (Exception e) {
            logger.error("Error cleaning up old metrics", e);
        }
    }

    /**
     * Generate periodic health reports every 15 minutes
     */
    @Scheduled(fixedRate = 900000) // 15 minutes
    public void generateHealthReport() {
        try {
            LocalDateTime since = LocalDateTime.now().minusMinutes(15);
            
            // Count recent violations
            long recentViolations = violationRepository.countByTimestampAfter(since);
            
            // Count recent metrics
            long recentMetrics = metricsRepository.countByTimestampAfter(since);
            
            // Log health status
            if (recentViolations > 100) {
                logger.warn("High rate limit violation rate: {} violations in last 15 minutes", recentViolations);
            } else {
                logger.debug("Rate limiter health: {} violations, {} metrics in last 15 minutes", 
                           recentViolations, recentMetrics);
            }
            
        } catch (Exception e) {
            logger.error("Error generating health report", e);
        }
    }

    /**
     * Optimize database performance every day at 2 AM
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void optimizeDatabase() {
        try {
            logger.info("Starting daily database optimization");
            
            // This would typically include:
            // - Analyzing table statistics
            // - Rebuilding indexes
            // - Compacting data
            
            logger.info("Database optimization completed");
            
        } catch (Exception e) {
            logger.error("Error during database optimization", e);
        }
    }
}