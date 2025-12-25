# Spring Boot Rate Limiter

A comprehensive rate limiting service built with Spring Boot that implements multiple rate limiting algorithms and provides extensive monitoring and analytics capabilities.

## Features

### 🚀 Multiple Rate Limiting Algorithms
- **Token Bucket**: Allows burst traffic up to bucket capacity
- **Leaky Bucket**: Smooths out traffic at a constant rate
- **Fixed Window**: Simple counter reset at fixed intervals
- **Sliding Window Log**: Precise tracking with request timestamps
- **Sliding Window Counter**: Approximation using sub-windows

### 🎯 Flexible Scoping
- **Global**: Applied to all requests across the system
- **User**: Applied per authenticated user
- **IP Address**: Applied per client IP address
- **API Endpoint**: Applied per specific API endpoint
- **Custom**: Applied using custom key logic

### 📊 Comprehensive Monitoring
- Real-time metrics and analytics
- Violation tracking and reporting
- Performance monitoring
- Health checks and alerts
- Prometheus metrics integration

### 🔧 Advanced Features
- Annotation-based rate limiting (`@RateLimit`)
- Distributed rate limiting with Redis
- Configurable burst capacity
- Priority-based rule evaluation
- Automatic cleanup and optimization
- Fail-open strategy for reliability

## Quick Start

### Prerequisites
- Java 17+
- Maven 3.6+
- Redis (optional, for distributed rate limiting)

### Installation

1. **Clone the repository**
```bash
git clone <repository-url>
cd spring-boot-rate-limiter
```

2. **Build the project**
```bash
mvn clean install
```

3. **Run the application**
```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

### Basic Usage

#### 1. Using Annotations

```java
@RestController
public class ApiController {
    
    @GetMapping("/api/data")
    @RateLimit(
        scope = RateLimitScope.IP,
        algorithm = RateLimitAlgorithm.TOKEN_BUCKET,
        requestsPerMinute = 10,
        message = "Too many requests. Please try again later."
    )
    public ResponseEntity<String> getData() {
        return ResponseEntity.ok("Data retrieved successfully");
    }
}
```

#### 2. Programmatic Usage

```java
@Autowired
private RateLimitService rateLimitService;

public void checkRateLimit() {
    RateLimitService.RateLimitResult result = rateLimitService.checkRateLimit(
        "user123", "192.168.1.1", "/api/data", null
    );
    
    if (!result.isAllowed()) {
        throw new RateLimitExceededException("Rate limit exceeded");
    }
}
```

## Configuration

### Application Properties

```yaml
# Rate Limiter Configuration
rate-limiter:
  enabled: true
  default-algorithm: TOKEN_BUCKET
  
  # Global Rate Limits
  global:
    requests-per-second: 1000
    requests-per-minute: 10000
    requests-per-hour: 100000
    burst-capacity: 2000
  
  # Per-User Rate Limits
  user:
    requests-per-second: 10
    requests-per-minute: 100
    requests-per-hour: 1000
    burst-capacity: 20
  
  # Monitoring
  monitoring:
    enabled: true
    metrics-enabled: true
    log-violations: true
    alert-threshold: 0.8

# Redis Configuration (for distributed rate limiting)
spring:
  redis:
    host: localhost
    port: 6379
    timeout: 2000ms
```

### Security Configuration

The application includes basic authentication:
- **User**: `user` / `password` (USER role)
- **Admin**: `admin` / `admin` (ADMIN role)

## API Endpoints

### Rate Limit Management

#### Create Rate Limit Rule
```http
POST /api/rate-limit/rules
Content-Type: application/json
Authorization: Basic admin:admin

{
  "scope": "IP",
  "algorithm": "TOKEN_BUCKET",
  "requestsPerMinute": 10,
  "burstCapacity": 5,
  "enabled": true,
  "priority": 1
}
```

#### Get All Rules
```http
GET /api/rate-limit/rules
Authorization: Basic admin:admin
```

#### Update Rule
```http
PUT /api/rate-limit/rules/{id}
Content-Type: application/json
Authorization: Basic admin:admin

{
  "requestsPerMinute": 20,
  "enabled": true
}
```

#### Delete Rule
```http
DELETE /api/rate-limit/rules/{id}
Authorization: Basic admin:admin
```

### Rate Limit Checking

#### Check Rate Limit
```http
POST /api/rate-limit/check
Content-Type: application/json

{
  "userId": "user123",
  "ipAddress": "192.168.1.1",
  "apiEndpoint": "/api/data"
}
```

#### Get Rate Limit Status
```http
GET /api/rate-limit/status/{ruleId}?key=user123
```

#### Reset Rate Limit
```http
POST /api/rate-limit/reset/{ruleId}?key=user123
Authorization: Basic admin:admin
```

### Metrics and Monitoring

#### Get Statistics
```http
GET /api/rate-limit/metrics/stats?since=2024-01-01T00:00:00
Authorization: Basic admin:admin
```

#### Get Violations
```http
GET /api/rate-limit/metrics/violations?page=0&size=20
Authorization: Basic admin:admin
```

#### Get System Health
```http
GET /api/rate-limit/metrics/health
Authorization: Basic admin:admin
```

### Demo Endpoints

The application includes several demo endpoints to test rate limiting:

#### Public Endpoint (IP-based limiting)
```http
GET /api/demo/public
```
- Rate limit: 10 requests per minute per IP
- Algorithm: Token Bucket
- Burst capacity: 5

#### User Endpoint (User-based limiting)
```http
GET /api/demo/user
Authorization: Basic user:password
```
- Rate limit: 20 requests per minute per user
- Algorithm: Leaky Bucket

#### Search Endpoint (Strict limiting)
```http
GET /api/demo/search?query=test
```
- Rate limit: 2 requests per second per IP
- Algorithm: Fixed Window

#### Upload Endpoint (Hourly limits)
```http
POST /api/demo/upload
Content-Type: application/json
Authorization: Basic user:password

{"file": "data"}
```
- Rate limit: 100 uploads per hour per user
- Algorithm: Sliding Window Log

## Rate Limiting Algorithms

### 1. Token Bucket
- **Best for**: APIs that need to allow burst traffic
- **How it works**: Tokens are added to a bucket at a fixed rate. Each request consumes a token.
- **Pros**: Allows bursts, smooth traffic shaping
- **Cons**: Can allow sudden bursts that might overwhelm downstream services

### 2. Leaky Bucket
- **Best for**: Smoothing out irregular traffic patterns
- **How it works**: Requests are processed at a fixed rate, excess requests are queued or dropped
- **Pros**: Smooth, predictable output rate
- **Cons**: No burst allowance, can introduce latency

### 3. Fixed Window
- **Best for**: Simple rate limiting with predictable reset times
- **How it works**: Counter resets at fixed time intervals
- **Pros**: Simple to implement, predictable behavior
- **Cons**: Can allow double the rate at window boundaries

### 4. Sliding Window Log
- **Best for**: Precise rate limiting requirements
- **How it works**: Maintains a log of request timestamps
- **Pros**: Most accurate, no boundary issues
- **Cons**: Higher memory usage, more complex

### 5. Sliding Window Counter
- **Best for**: Balance between accuracy and efficiency
- **How it works**: Uses multiple sub-windows to approximate sliding behavior
- **Pros**: Good accuracy, lower memory usage than log
- **Cons**: Approximation, not 100% accurate

## Monitoring and Analytics

### Metrics Available
- Total requests (allowed/blocked)
- Request rate per second/minute/hour
- Top violating IPs and users
- Algorithm performance statistics
- System health indicators

### Prometheus Integration
The application exposes metrics in Prometheus format at `/actuator/prometheus`:

```
# Rate limiter metrics
rate_limiter_requests_total{status="allowed"} 1000
rate_limiter_requests_total{status="blocked"} 50
rate_limiter_violations_total 50
rate_limiter_active_rules 5
```

### Health Checks
Monitor system health at `/actuator/health` and `/api/rate-limit/metrics/health`

## Testing

### Run Unit Tests
```bash
mvn test
```

### Run Integration Tests
```bash
mvn verify
```

### Manual Testing with curl

Test the public endpoint:
```bash
# Should succeed initially
curl -X GET http://localhost:8080/api/demo/public

# After 10 requests in a minute, should return 429
for i in {1..15}; do
  curl -X GET http://localhost:8080/api/demo/public
  echo "Request $i"
done
```

Test with authentication:
```bash
curl -X GET http://localhost:8080/api/demo/user \
  -u user:password
```

## Performance Considerations

### Memory Usage
- Token Bucket: O(number of unique keys)
- Leaky Bucket: O(number of unique keys)
- Fixed Window: O(number of unique keys)
- Sliding Window Log: O(number of requests in window)
- Sliding Window Counter: O(number of unique keys × sub-windows)

### Redis Usage
For distributed deployments, enable Redis to share rate limit state across instances:

```yaml
rate-limiter:
  distributed:
    enabled: true
    sync-interval: 1000
```

### Cleanup
The application automatically cleans up old data:
- Violations older than 7 days (configurable)
- Metrics older than 30 days (configurable)
- Runs cleanup tasks periodically

## Troubleshooting

### Common Issues

1. **Rate limits not working**
   - Check if `rate-limiter.enabled=true`
   - Verify rule configuration
   - Check logs for errors

2. **High memory usage**
   - Enable Redis for distributed caching
   - Reduce retention periods
   - Monitor cleanup tasks

3. **Performance issues**
   - Use appropriate algorithm for use case
   - Enable Redis for better performance
   - Monitor system metrics

### Logging
Enable debug logging for troubleshooting:

```yaml
logging:
  level:
    com.example.ratelimiter: DEBUG
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Support

For questions and support:
- Create an issue in the repository
- Check the documentation
- Review the test cases for usage examples