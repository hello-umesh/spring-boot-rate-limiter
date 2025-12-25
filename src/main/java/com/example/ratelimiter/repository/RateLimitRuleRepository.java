package com.example.ratelimiter.repository;

import com.example.ratelimiter.entity.RateLimitRule;
import com.example.ratelimiter.enums.RateLimitScope;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RateLimitRuleRepository extends JpaRepository<RateLimitRule, Long> {
    
    List<RateLimitRule> findByEnabledTrueOrderByPriorityDesc();
    
    List<RateLimitRule> findByScopeAndEnabledTrueOrderByPriorityDesc(RateLimitScope scope);
    
    List<RateLimitRule> findByScopeAndScopeKeyAndEnabledTrueOrderByPriorityDesc(RateLimitScope scope, String scopeKey);
    
    List<RateLimitRule> findByApiEndpointAndEnabledTrueOrderByPriorityDesc(String apiEndpoint);
    
    @Query("SELECT r FROM RateLimitRule r WHERE r.enabled = true AND " +
           "(r.scope = 'GLOBAL' OR " +
           "(r.scope = 'USER' AND r.scopeKey = :userId) OR " +
           "(r.scope = 'IP' AND r.scopeKey = :ipAddress) OR " +
           "(r.scope = 'API' AND r.apiEndpoint = :apiEndpoint) OR " +
           "(r.scope = 'CUSTOM' AND r.scopeKey = :customKey)) " +
           "ORDER BY r.priority DESC")
    List<RateLimitRule> findApplicableRules(@Param("userId") String userId,
                                           @Param("ipAddress") String ipAddress,
                                           @Param("apiEndpoint") String apiEndpoint,
                                           @Param("customKey") String customKey);
    
    @Query("SELECT r FROM RateLimitRule r WHERE r.enabled = true AND r.apiEndpoint LIKE :pattern ORDER BY r.priority DESC")
    List<RateLimitRule> findByApiEndpointPattern(@Param("pattern") String pattern);
    
    Optional<RateLimitRule> findByNameAndEnabled(String name, Boolean enabled);
    
    @Query("SELECT COUNT(r) FROM RateLimitRule r WHERE r.enabled = true")
    Long countEnabledRules();
    
    @Query("SELECT r.scope, COUNT(r) FROM RateLimitRule r WHERE r.enabled = true GROUP BY r.scope")
    List<Object[]> countRulesByScope();
    
    List<RateLimitRule> findByCreatedBy(String createdBy);
    
    @Query("SELECT r FROM RateLimitRule r WHERE r.enabled = true AND " +
           "r.scope IN ('GLOBAL', 'IP') AND " +
           "(r.scopeKey IS NULL OR r.scopeKey = :ipAddress) " +
           "ORDER BY r.priority DESC")
    List<RateLimitRule> findGlobalAndIpRules(@Param("ipAddress") String ipAddress);
    
    @Query("SELECT r FROM RateLimitRule r WHERE r.enabled = true AND " +
           "r.scope = 'USER' AND r.scopeKey = :userId " +
           "ORDER BY r.priority DESC")
    List<RateLimitRule> findUserRules(@Param("userId") String userId);
}