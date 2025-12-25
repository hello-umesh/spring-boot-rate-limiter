# Deployment Instructions

## GitHub Repository Setup

To push this project to a new GitHub repository named "system-design", follow these steps:

### 1. Create a new repository on GitHub
1. Go to https://github.com/new
2. Repository name: `system-design`
3. Description: `System Design Implementations - Rate Limiter, URL Shortener, and more`
4. Set to Public or Private as desired
5. Do NOT initialize with README, .gitignore, or license (we already have these)
6. Click "Create repository"

### 2. Push the local repository to GitHub

```bash
# Add the remote origin (replace YOUR_USERNAME with your GitHub username)
git remote add origin https://github.com/YOUR_USERNAME/system-design.git

# Rename the default branch to main (if needed)
git branch -M main

# Push the code to GitHub
git push -u origin main
```

### 3. Alternative: Using GitHub CLI (if installed)
```bash
# Create repository and push in one command
gh repo create system-design --public --source=. --remote=origin --push
```

## Project Structure

This repository contains a comprehensive Spring Boot Rate Limiter implementation with:

- **5 Rate Limiting Algorithms**: Token Bucket, Leaky Bucket, Fixed Window, Sliding Window Log, Sliding Window Counter
- **Multiple Scoping Options**: Global, User, IP, API Endpoint, Custom
- **Comprehensive Monitoring**: Metrics, violations tracking, health checks
- **Production Ready**: Security, Redis integration, scheduled cleanup
- **Complete Testing**: Unit tests and demo scripts
- **Extensive Documentation**: README with API examples and usage guides

## Quick Start After Deployment

1. Clone the repository:
```bash
git clone https://github.com/YOUR_USERNAME/system-design.git
cd system-design
```

2. Run the application:
```bash
./mvnw spring-boot:run
```

3. Test the rate limiter:
```bash
# On Linux/Mac
chmod +x demo-scripts/test-rate-limiter.sh
./demo-scripts/test-rate-limiter.sh

# On Windows
demo-scripts/test-rate-limiter.bat
```

## Repository Features

- ✅ Complete Spring Boot Rate Limiter implementation
- ✅ Multiple algorithms with different use cases
- ✅ Annotation-based rate limiting (@RateLimit)
- ✅ Comprehensive monitoring and analytics
- ✅ Redis integration for distributed rate limiting
- ✅ Security configuration with role-based access
- ✅ Extensive API documentation
- ✅ Unit tests and integration examples
- ✅ Demo scripts for testing
- ✅ Production-ready configuration

## Future Additions

This repository can be extended with other system design implementations:
- URL Shortener (already implemented in workspace)
- Load Balancer
- Distributed Cache
- Message Queue
- API Gateway
- And more system design patterns

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## License

MIT License - see LICENSE file for details