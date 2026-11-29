# Job Portal with Innovation Module 🚀

A comprehensive job portal application with advanced features including OTP verification, AI-powered chatbot, maps integration, and enterprise-grade resilience patterns.

## ✨ Features

### Core Features
- 👥 User Registration & Authentication
- 💼 Job Posting & Management
- 📝 Application Tracking
- 👨‍💼 Employer Dashboard
- 🎓 Student Profile Management

### Innovation Module (NEW!)
- 📱 **OTP Verification** - SMS & Email verification with rate limiting
- 🤖 **AI-Powered Chatbot** - OpenAI integration for job assistance
- 🗺️ **Maps Integration** - Location-based job search with Google Maps
- 📧 **Enhanced Notifications** - HTML emails & SMS notifications
- 📊 **Health Monitoring** - Real-time API health checks & metrics
- 🛡️ **Enterprise Resilience** - Circuit breakers, retry logic, rate limiting
- 💾 **Redis Caching** - Distributed caching for performance

## 🚀 Quick Start

### Prerequisites
- Java 17 or higher
- MySQL 8.0 or higher
- Maven (included via wrapper)

### One-Click Run

**Windows:**
```bash
RUN.bat
```

**Linux/Mac:**
```bash
chmod +x RUN.sh
./RUN.sh
```

That's it! The application will be available at **http://localhost:9090**

## 📚 Documentation

| Document | Description |
|----------|-------------|
| [HOW_TO_RUN.md](HOW_TO_RUN.md) | **Start here!** Complete guide to run the application |
| [QUICK_START.md](QUICK_START.md) | Alternative setup options & development tips |
| [API_DOCUMENTATION.md](API_DOCUMENTATION.md) | All API endpoints with examples |
| [SECURITY_AUDIT.md](SECURITY_AUDIT.md) | Security features & best practices |
| [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) | Production deployment guide |

## 🏗️ Architecture

### Technology Stack
- **Backend:** Spring Boot 3.x, Java 17
- **Database:** MySQL 8.0
- **Cache:** Redis 6+
- **Template Engine:** Thymeleaf
- **Security:** Spring Security with JWT
- **Resilience:** Resilience4j (Circuit Breaker, Retry, Rate Limiting)
- **API Integration:** Twilio, OpenAI, Google Maps

### Innovation Module Components

```
┌─────────────────────────────────────────────────────────┐
│                    API Gateway Layer                     │
│  (Circuit Breakers, Retry Logic, Timeout Management)    │
└─────────────────────────────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        │                   │                   │
┌───────▼────────┐  ┌──────▼──────┐  ┌────────▼────────┐
│  OTP Service   │  │   Chatbot   │  │  Maps Service   │
│  - SMS/Email   │  │  - OpenAI   │  │  - Geocoding    │
│  - Validation  │  │  - Sessions │  │  - Distance     │
│  - Rate Limit  │  │  - Context  │  │  - Filtering    │
└────────────────┘  └─────────────┘  └─────────────────┘
        │                   │                   │
        └───────────────────┼───────────────────┘
                            │
                    ┌───────▼────────┐
                    │  Redis Cache   │
                    │  - Rate Limits │
                    │  - Geocoding   │
                    │  - Sessions    │
                    └────────────────┘
```

## 🔧 Configuration

### Default Configuration
- **Port:** 9090
- **Database:** MySQL on localhost:3306
- **Redis:** localhost:6379 (optional)
- **Profile:** default (development)

### Environment Variables (Optional)

For full functionality, set these environment variables:

```bash
# SMS (Twilio)
TWILIO_ACCOUNT_SID=your_account_sid
TWILIO_AUTH_TOKEN=your_auth_token
TWILIO_PHONE_NUMBER=+1234567890

# AI Chatbot (OpenAI)
OPENAI_API_KEY=sk-your-openai-key

# Maps (Google)
GOOGLE_MAPS_API_KEY=your_maps_key
```

**Note:** The application works without these keys using mock implementations!

## 🧪 Testing

### Run Tests
```bash
# All tests
./mvnw test

# Skip tests
./mvnw clean package -DskipTests
```

### Test Coverage
- Unit Tests: Service layer logic
- Integration Tests: API endpoints
- Property-Based Tests: Correctness properties (optional)

## 📊 Monitoring

### Health Check
```bash
curl http://localhost:9090/actuator/health
```

### Metrics
```bash
curl http://localhost:9090/actuator/metrics
```

### Service Health
```bash
curl http://localhost:9090/api/health/services
```

## 🔒 Security Features

- ✅ Password encryption (BCrypt)
- ✅ OTP hashing before storage
- ✅ API key encryption (AES-256)
- ✅ Input sanitization (XSS, SQL injection)
- ✅ Rate limiting (5 OTP requests/hour)
- ✅ CSRF protection
- ✅ Role-based access control
- ✅ Secure session management

See [SECURITY_AUDIT.md](SECURITY_AUDIT.md) for details.

## 📦 Project Structure

```
job-portal/
├── src/main/java/com/jobportal/
│   ├── config/          # Configuration classes
│   ├── controller/      # REST & MVC controllers
│   ├── model/           # Entity classes
│   ├── repository/      # JPA repositories
│   ├── service/         # Business logic
│   ├── security/        # Security configuration
│   ├── util/            # Utility classes
│   └── exception/       # Exception handlers
├── src/main/resources/
│   ├── templates/       # Thymeleaf templates
│   ├── static/          # CSS, JS, images
│   └── db/migration/    # Flyway migrations
├── .kiro/specs/         # Specification documents
├── RUN.bat              # One-click run (Windows)
├── RUN.sh               # One-click run (Linux/Mac)
├── setup-database.*     # Database setup scripts
└── pom.xml              # Maven dependencies
```

## 🎯 API Endpoints

### Innovation Module APIs

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/otp/generate/registration` | POST | Generate OTP for registration |
| `/api/otp/generate/password-reset` | POST | Generate OTP for password reset |
| `/api/otp/validate` | POST | Validate OTP code |
| `/api/chatbot/session` | POST | Create chat session |
| `/api/chatbot/message` | POST | Send message to chatbot |
| `/api/chatbot/history/{id}` | GET | Get chat history |
| `/api/health/services` | GET | Check all services health |
| `/api/health/metrics/{service}` | GET | Get service metrics |

See [API_DOCUMENTATION.md](API_DOCUMENTATION.md) for complete API reference.

## 🚢 Deployment

### Local Development
```bash
./mvnw spring-boot:run
```

### Production
```bash
# Build
./mvnw clean package -DskipTests

# Run with production profile
java -jar target/job-portal-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

### Docker
```bash
docker build -t jobportal:latest .
docker-compose up -d
```

See [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) for detailed deployment instructions.

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Run tests: `./mvnw test`
5. Submit a pull request

## 📝 Specification Documents

The Innovation Module was built using spec-driven development:

- **Requirements:** `.kiro/specs/innovation-module/requirements.md`
- **Design:** `.kiro/specs/innovation-module/design.md`
- **Tasks:** `.kiro/specs/innovation-module/tasks.md`

## 🐛 Troubleshooting

### Common Issues

**Port already in use:**
```properties
# Change in application.properties
server.port=8080
```

**MySQL connection failed:**
```bash
# Check MySQL is running
mysql --version
# Create database
mysql -u root -p < setup-database.sql
```

**Redis connection error:**
```properties
# Redis is optional - comment out in application.properties
# spring.data.redis.host=localhost
```

See [HOW_TO_RUN.md](HOW_TO_RUN.md) for more troubleshooting tips.

## 📄 License

This project is licensed under the MIT License.

## 👥 Authors

- Innovation Module Implementation: May 2026
- Spec-driven development using Kiro AI

## 🙏 Acknowledgments

- Spring Boot Team
- Resilience4j
- Twilio, OpenAI, Google Maps APIs
- Redis, MySQL communities

---

**Ready to get started?** → [HOW_TO_RUN.md](HOW_TO_RUN.md)

**Need help?** → Check the documentation links above

**Version:** 1.0.0 | **Last Updated:** May 4, 2026
