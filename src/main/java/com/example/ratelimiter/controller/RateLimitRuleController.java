package com.example.ratelimiter.controller;

import com.example.ratelimiter.entity.RateLimitRule;
import com.example.ratelimiter.enums.RateLimitAlgorithm;
import com.example.ratelimiter.enums.RateLimitScope;
import com.example.ratelimiter.service.RateLimitRuleService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/rate-limit/rules")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class RateLimitRuleController {
    
    private static final Logger logger = LoggerFactory.getLogger(RateLimitRuleController.class);
    
    @Autowired
    private RateLimitRuleService ruleService;

    @GetMapping
    public ResponseEntity<Page<RateLimitRule>> getAllRules(Pageable pageable) {
        try {
            Page<RateLimitRule> rules = ruleService.getAllRules(pageable);
            return ResponseEntity.ok(rules);
        } catch (Exception e) {
            logger.error("Error fetching rules", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/enabled")
    public ResponseEntity<List<RateLimitRule>> getEnabledRules() {
        try {
            List<RateLimitRule> rules = ruleService.getEnabledRules();
            return ResponseEntity.ok(rules);
        } catch (Exception e) {
            logger.error("Error fetching enabled rules", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<RateLimitRule> getRuleById(@PathVariable Long id) {
        try {
            Optional<RateLimitRule> rule = ruleService.getRuleById(id);
            return rule.map(ResponseEntity::ok)
                      .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            logger.error("Error fetching rule by ID: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/scope/{scope}")
    public ResponseEntity<List<RateLimitRule>> getRulesByScope(@PathVariable RateLimitScope scope) {
        try {
            List<RateLimitRule> rules = ruleService.getRulesByScope(scope);
            return ResponseEntity.ok(rules);
        } catch (Exception e) {
            logger.error("Error fetching rules by scope: {}", scope, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/api-endpoint")
    public ResponseEntity<List<RateLimitRule>> getRulesByApiEndpoint(@RequestParam String endpoint) {
        try {
            List<RateLimitRule> rules = ruleService.getRulesByApiEndpoint(endpoint);
            return ResponseEntity.ok(rules);
        } catch (Exception e) {
            logger.error("Error fetching rules by API endpoint: {}", endpoint, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping
    public ResponseEntity<?> createRule(@Valid @RequestBody RateLimitRule rule, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            rule.setCreatedBy(authentication.getName());
            RateLimitRule createdRule = ruleService.createRule(rule);
            
            logger.info("Created rate limit rule: {} by user: {}", createdRule.getId(), authentication.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(createdRule);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Invalid request",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Error creating rule", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateRule(@PathVariable Long id, 
                                       @Valid @RequestBody RateLimitRule rule,
                                       Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            rule.setUpdatedBy(authentication.getName());
            RateLimitRule updatedRule = ruleService.updateRule(id, rule);
            
            logger.info("Updated rate limit rule: {} by user: {}", id, authentication.getName());
            return ResponseEntity.ok(updatedRule);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Invalid request",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Error updating rule: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRule(@PathVariable Long id, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            ruleService.deleteRule(id);
            
            logger.info("Deleted rate limit rule: {} by user: {}", id, authentication.getName());
            return ResponseEntity.ok(Map.of(
                "message", "Rule deleted successfully",
                "id", id
            ));
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error deleting rule: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<?> enableRule(@PathVariable Long id, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            RateLimitRule rule = ruleService.enableRule(id);
            
            logger.info("Enabled rate limit rule: {} by user: {}", id, authentication.getName());
            return ResponseEntity.ok(rule);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error enabling rule: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<?> disableRule(@PathVariable Long id, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            RateLimitRule rule = ruleService.disableRule(id);
            
            logger.info("Disabled rate limit rule: {} by user: {}", id, authentication.getName());
            return ResponseEntity.ok(rule);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error disabling rule: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/defaults")
    public ResponseEntity<?> createDefaultRules(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "Authentication required"
            ));
        }
        
        try {
            List<RateLimitRule> defaultRules = ruleService.createDefaultRules();
            
            logger.info("Created {} default rules by user: {}", defaultRules.size(), authentication.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Default rules created successfully",
                "count", defaultRules.size(),
                "rules", defaultRules
            ));
            
        } catch (Exception e) {
            logger.error("Error creating default rules", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getRuleStats() {
        try {
            long enabledCount = ruleService.getEnabledRulesCount();
            List<Object[]> scopeStats = ruleService.getRuleCountByScope();
            
            return ResponseEntity.ok(Map.of(
                "enabledRules", enabledCount,
                "rulesByScope", scopeStats,
                "availableScopes", RateLimitScope.values(),
                "availableAlgorithms", RateLimitAlgorithm.values()
            ));
            
        } catch (Exception e) {
            logger.error("Error fetching rule stats", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error",
                "message", e.getMessage()
            ));
        }
    }
}