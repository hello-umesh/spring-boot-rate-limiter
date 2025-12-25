#!/bin/bash

# Spring Boot Rate Limiter Demo Script
# This script demonstrates various rate limiting scenarios

BASE_URL="http://localhost:8080"
USER_CREDS="user:password"
ADMIN_CREDS="admin:admin"

echo "🚀 Spring Boot Rate Limiter Demo"
echo "================================="
echo ""

# Function to make HTTP requests and show results
make_request() {
    local url=$1
    local method=${2:-GET}
    local auth=${3:-""}
    local data=${4:-""}
    
    if [ -n "$auth" ]; then
        if [ -n "$data" ]; then
            response=$(curl -s -w "\n%{http_code}" -X $method -u $auth -H "Content-Type: application/json" -d "$data" "$url")
        else
            response=$(curl -s -w "\n%{http_code}" -X $method -u $auth "$url")
        fi
    else
        if [ -n "$data" ]; then
            response=$(curl -s -w "\n%{http_code}" -X $method -H "Content-Type: application/json" -d "$data" "$url")
        else
            response=$(curl -s -w "\n%{http_code}" -X $method "$url")
        fi
    fi
    
    http_code=$(echo "$response" | tail -n1)
    body=$(echo "$response" | head -n -1)
    
    if [ "$http_code" = "200" ]; then
        echo "✅ SUCCESS ($http_code)"
    elif [ "$http_code" = "429" ]; then
        echo "🚫 RATE LIMITED ($http_code)"
    else
        echo "❌ ERROR ($http_code)"
    fi
    
    # Show rate limit headers if present
    headers=$(curl -s -I -X $method ${auth:+-u $auth} "$url" 2>/dev/null)
    if echo "$headers" | grep -q "X-RateLimit"; then
        echo "$headers" | grep "X-RateLimit" | sed 's/^/   /'
    fi
    
    echo ""
}

# Test 1: Public endpoint with IP-based rate limiting
echo "📋 Test 1: Public Endpoint (IP-based Rate Limiting)"
echo "Rate limit: 10 requests per minute, burst capacity: 5"
echo "Making 15 requests to test rate limiting..."
echo ""

for i in {1..15}; do
    echo -n "Request $i: "
    make_request "$BASE_URL/api/demo/public"
    sleep 0.5
done

echo "⏳ Waiting 5 seconds before next test..."
sleep 5

# Test 2: User endpoint with authentication
echo "📋 Test 2: User Endpoint (User-based Rate Limiting)"
echo "Rate limit: 20 requests per minute per user"
echo "Making 10 requests with authentication..."
echo ""

for i in {1..10}; do
    echo -n "Request $i: "
    make_request "$BASE_URL/api/demo/user" "GET" "$USER_CREDS"
    sleep 0.3
done

echo "⏳ Waiting 3 seconds before next test..."
sleep 3

# Test 3: Search endpoint with strict rate limiting
echo "📋 Test 3: Search Endpoint (Strict Rate Limiting)"
echo "Rate limit: 2 requests per second"
echo "Making 5 requests quickly to test rate limiting..."
echo ""

for i in {1..5}; do
    echo -n "Search request $i: "
    make_request "$BASE_URL/api/demo/search?query=test$i"
    sleep 0.2
done

echo "⏳ Waiting 2 seconds before next test..."
sleep 2

# Test 4: Upload endpoint
echo "📋 Test 4: Upload Endpoint (Hourly Limits)"
echo "Rate limit: 100 uploads per hour per user"
echo "Making 3 upload requests..."
echo ""

for i in {1..3}; do
    echo -n "Upload request $i: "
    make_request "$BASE_URL/api/demo/upload" "POST" "$USER_CREDS" '{"file":"test-file-'$i'.txt","size":1024}'
    sleep 1
done

# Test 5: API key endpoint
echo "📋 Test 5: API Key Endpoint (Custom Key Rate Limiting)"
echo "Rate limit: 50 requests per minute per API key"
echo "Making 5 requests with API key..."
echo ""

for i in {1..5}; do
    echo -n "API request $i: "
    make_request "$BASE_URL/api/demo/api/test-api-key-123"
    sleep 0.5
done

# Test 6: Heavy operation endpoint
echo "📋 Test 6: Heavy Operation Endpoint (Very Strict Limits)"
echo "Rate limit: 5 operations per hour per user"
echo "Making 3 heavy operation requests..."
echo ""

for i in {1..3}; do
    echo -n "Heavy operation $i: "
    make_request "$BASE_URL/api/demo/heavy-operation" "POST" "$USER_CREDS" '{"operation":"process-data","data":"large-dataset-'$i'"}'
    sleep 2
done

# Test 7: Check system status and metrics
echo "📋 Test 7: System Status and Metrics"
echo ""

echo "System Status:"
make_request "$BASE_URL/api/demo/status"

echo "System Health (requires admin):"
make_request "$BASE_URL/api/rate-limit/metrics/health" "GET" "$ADMIN_CREDS"

echo "Recent Statistics (requires admin):"
make_request "$BASE_URL/api/rate-limit/metrics/stats" "GET" "$ADMIN_CREDS"

# Test 8: Rate limit rule management
echo "📋 Test 8: Rate Limit Rule Management (Admin Only)"
echo ""

echo "Creating a new rate limit rule:"
rule_data='{
  "scope": "IP",
  "algorithm": "TOKEN_BUCKET",
  "requestsPerMinute": 5,
  "burstCapacity": 2,
  "enabled": true,
  "priority": 1,
  "description": "Demo rule created by test script"
}'
make_request "$BASE_URL/api/rate-limit/rules" "POST" "$ADMIN_CREDS" "$rule_data"

echo "Getting all rate limit rules:"
make_request "$BASE_URL/api/rate-limit/rules" "GET" "$ADMIN_CREDS"

# Test 9: Violation monitoring
echo "📋 Test 9: Violation Monitoring"
echo ""

echo "Recent violations (requires admin):"
make_request "$BASE_URL/api/rate-limit/metrics/violations?page=0&size=5" "GET" "$ADMIN_CREDS"

echo ""
echo "🎉 Demo completed!"
echo ""
echo "📊 Summary:"
echo "- Tested multiple rate limiting algorithms"
echo "- Demonstrated different scoping strategies"
echo "- Showed monitoring and metrics capabilities"
echo "- Verified admin functionality"
echo ""
echo "💡 Tips:"
echo "- Check the application logs for detailed information"
echo "- Visit http://localhost:8080/h2-console to view the database"
echo "- Use http://localhost:8080/actuator/health for health checks"
echo "- Access Prometheus metrics at http://localhost:8080/actuator/prometheus"
echo ""
echo "🔗 Useful URLs:"
echo "- H2 Console: http://localhost:8080/h2-console (JDBC URL: jdbc:h2:mem:ratelimiter)"
echo "- Actuator Health: http://localhost:8080/actuator/health"
echo "- Prometheus Metrics: http://localhost:8080/actuator/prometheus"
echo "- API Documentation: Check the README.md file"