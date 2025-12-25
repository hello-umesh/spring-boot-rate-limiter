@echo off
REM Spring Boot Rate Limiter Demo Script for Windows
REM This script demonstrates various rate limiting scenarios

set BASE_URL=http://localhost:8080
set USER_CREDS=user:password
set ADMIN_CREDS=admin:admin

echo 🚀 Spring Boot Rate Limiter Demo
echo =================================
echo.

echo 📋 Test 1: Public Endpoint (IP-based Rate Limiting)
echo Rate limit: 10 requests per minute, burst capacity: 5
echo Making 15 requests to test rate limiting...
echo.

for /L %%i in (1,1,15) do (
    echo Request %%i:
    curl -s -w "HTTP Status: %%{http_code}\n" %BASE_URL%/api/demo/public
    timeout /t 1 /nobreak >nul
    echo.
)

echo ⏳ Waiting 5 seconds before next test...
timeout /t 5 /nobreak >nul

echo 📋 Test 2: User Endpoint (User-based Rate Limiting)
echo Rate limit: 20 requests per minute per user
echo Making 10 requests with authentication...
echo.

for /L %%i in (1,1,10) do (
    echo Request %%i:
    curl -s -w "HTTP Status: %%{http_code}\n" -u %USER_CREDS% %BASE_URL%/api/demo/user
    timeout /t 1 /nobreak >nul
    echo.
)

echo ⏳ Waiting 3 seconds before next test...
timeout /t 3 /nobreak >nul

echo 📋 Test 3: Search Endpoint (Strict Rate Limiting)
echo Rate limit: 2 requests per second
echo Making 5 requests quickly to test rate limiting...
echo.

for /L %%i in (1,1,5) do (
    echo Search request %%i:
    curl -s -w "HTTP Status: %%{http_code}\n" "%BASE_URL%/api/demo/search?query=test%%i"
    echo.
)

echo ⏳ Waiting 2 seconds before next test...
timeout /t 2 /nobreak >nul

echo 📋 Test 4: Upload Endpoint (Hourly Limits)
echo Rate limit: 100 uploads per hour per user
echo Making 3 upload requests...
echo.

for /L %%i in (1,1,3) do (
    echo Upload request %%i:
    curl -s -w "HTTP Status: %%{http_code}\n" -X POST -u %USER_CREDS% -H "Content-Type: application/json" -d "{\"file\":\"test-file-%%i.txt\",\"size\":1024}" %BASE_URL%/api/demo/upload
    timeout /t 1 /nobreak >nul
    echo.
)

echo 📋 Test 5: API Key Endpoint (Custom Key Rate Limiting)
echo Rate limit: 50 requests per minute per API key
echo Making 5 requests with API key...
echo.

for /L %%i in (1,1,5) do (
    echo API request %%i:
    curl -s -w "HTTP Status: %%{http_code}\n" %BASE_URL%/api/demo/api/test-api-key-123
    timeout /t 1 /nobreak >nul
    echo.
)

echo 📋 Test 6: Heavy Operation Endpoint (Very Strict Limits)
echo Rate limit: 5 operations per hour per user
echo Making 3 heavy operation requests...
echo.

for /L %%i in (1,1,3) do (
    echo Heavy operation %%i:
    curl -s -w "HTTP Status: %%{http_code}\n" -X POST -u %USER_CREDS% -H "Content-Type: application/json" -d "{\"operation\":\"process-data\",\"data\":\"large-dataset-%%i\"}" %BASE_URL%/api/demo/heavy-operation
    timeout /t 2 /nobreak >nul
    echo.
)

echo 📋 Test 7: System Status and Metrics
echo.

echo System Status:
curl -s %BASE_URL%/api/demo/status
echo.
echo.

echo System Health (requires admin):
curl -s -u %ADMIN_CREDS% %BASE_URL%/api/rate-limit/metrics/health
echo.
echo.

echo Recent Statistics (requires admin):
curl -s -u %ADMIN_CREDS% %BASE_URL%/api/rate-limit/metrics/stats
echo.
echo.

echo 📋 Test 8: Rate Limit Rule Management (Admin Only)
echo.

echo Creating a new rate limit rule:
curl -s -w "HTTP Status: %%{http_code}\n" -X POST -u %ADMIN_CREDS% -H "Content-Type: application/json" -d "{\"scope\":\"IP\",\"algorithm\":\"TOKEN_BUCKET\",\"requestsPerMinute\":5,\"burstCapacity\":2,\"enabled\":true,\"priority\":1,\"description\":\"Demo rule created by test script\"}" %BASE_URL%/api/rate-limit/rules
echo.

echo Getting all rate limit rules:
curl -s -u %ADMIN_CREDS% %BASE_URL%/api/rate-limit/rules
echo.
echo.

echo 📋 Test 9: Violation Monitoring
echo.

echo Recent violations (requires admin):
curl -s -u %ADMIN_CREDS% "%BASE_URL%/api/rate-limit/metrics/violations?page=0&size=5"
echo.
echo.

echo 🎉 Demo completed!
echo.
echo 📊 Summary:
echo - Tested multiple rate limiting algorithms
echo - Demonstrated different scoping strategies
echo - Showed monitoring and metrics capabilities
echo - Verified admin functionality
echo.
echo 💡 Tips:
echo - Check the application logs for detailed information
echo - Visit http://localhost:8080/h2-console to view the database
echo - Use http://localhost:8080/actuator/health for health checks
echo - Access Prometheus metrics at http://localhost:8080/actuator/prometheus
echo.
echo 🔗 Useful URLs:
echo - H2 Console: http://localhost:8080/h2-console (JDBC URL: jdbc:h2:mem:ratelimiter)
echo - Actuator Health: http://localhost:8080/actuator/health
echo - Prometheus Metrics: http://localhost:8080/actuator/prometheus
echo - API Documentation: Check the README.md file

pause