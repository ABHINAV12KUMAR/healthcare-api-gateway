# API Gateway

A Spring Cloud Gateway service that provides centralized routing, authentication, 
and load balancing for microservices in a healthcare patient management system.

## Overview

This API Gateway acts as the single entry point for all client requests, 
routing them to appropriate backend microservices based on URL patterns and HTTP methods. 
It implements JWT-based authentication to secure protected endpoints and forwards user context to downstream services.

## Features

- **Centralized Routing**: Routes requests to appropriate microservices based on path and HTTP method
- **JWT Authentication**: Validates JWT tokens and extracts user information for protected endpoints
- **User Context Propagation**: Forwards authenticated user information via HTTP headers
- **Public Path Support**: Allows unauthenticated access to specific endpoints (login, register)
- **Multi-Environment Support**: Separate configurations for development, staging, and pre-production environments
- **CQRS Pattern Support**: Separate routing for command (write) and query (read) operations

## Technology Stack

- **Java**: 17
- **Spring Boot**: 3.5.14
- **Spring Cloud Gateway**: 2025.0.2
- **JWT (JJWT)**: 0.11.5
- **Lombok**: For reducing boilerplate code
- **Maven**: Build and dependency management

## Architecture

The gateway implements a microservices architecture with the following components:

### Microservices

1. **Patient Command Service** (Port 8081)
   - Handles write operations (POST, PUT, DELETE)
   - Path: `/api/v1/patients/**`
   
2. **Patient Query Service** (Port 8082)
   - Handles read operations (GET)
   - Path: `/api/v1/patients/**`
   
3. **Notification Service** (Port 8083)
   - Handles notification operations
   - Path: `/api/v1/notify/**`

### Gateway Components

- **GatewayConfig**: Defines route definitions and service URLs
- **JwtAuthenticationFilter**: Implements JWT validation and user context propagation
- **JwtUtil**: Utility class for JWT token parsing and validation

## Project Structure

```
api-gateway/
├── src/
│   ├── main/
│   │   ├── java/com/api_gataway/
│   │   │   ├── ApiGatewayApplication.java    # Main application entry point
│   │   │   ├── config/
│   │   │   │   └── GatewayConfig.java        # Route configuration
│   │   │   ├── filter/
│   │   │   │   └── JwtAuthenticationFilter.java # JWT authentication filter
│   │   │   └── util/
│   │   │       └── JwtUtil.java              # JWT utility functions
│   │   └── resources/
│   │       ├── application.yaml              # Default configuration
│   │       ├── application-dev.yaml          # Development environment
│   │       ├── application-stage.yaml        # Staging environment
│   │       └── application-preprod.yaml      # Pre-production environment
│   └── test/
│       └── java/com/api_gataway/
│           └── ApiGatewayApplicationTests.java
├── pom.xml                                   # Maven dependencies
└── README.md
```

## Configuration

### Default Configuration (application.yaml)

- **Gateway Port**: 9090
- **JWT Secret**: default-secret-key-change-in-production
- **Service URLs**:
  - Command Service: http://localhost:8081
  - Query Service: http://localhost:8082
  - Notification Service: http://localhost:8083

### Environment-Specific Configurations

#### Development (application-dev.yaml)
- **Port**: 9090
- **JWT Secret**: Development-specific secret
- **Service URLs**: localhost endpoints

#### Staging (application-stage.yaml)
- **Port**: 9091
- **JWT Secret**: Staging-specific secret
- **Service URLs**: stage-command-service, stage-query-service, stage-notification-service

#### Pre-Production (application-preprod.yaml)
- **Port**: 9092
- **JWT Secret**: Pre-production-specific secret
- **Service URLs**: preprod-command-service, preprod-query-service, preprod-notification-service

## Installation

### Prerequisites

- Java 17 or higher
- Maven 3.6 or higher
- Access to backend microservices (command-service, query-service, notification-service)

### Build the Project

```bash
# Using Maven wrapper
./mvnw clean install

# Or using system Maven
mvn clean install
```

### Running the Application

#### Development Environment

```bash
# Using Maven wrapper
./mvnw spring-boot:run

# Or using system Maven
mvn spring-boot:run

# Or run the JAR directly
java -jar target/api-gateway-0.0.1-SNAPSHOT.jar
```

#### Specific Environment

```bash
# Development
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Staging
./mvnw spring-boot:run -Dspring-boot.run.profiles=stage

# Pre-production
./mvnw spring-boot:run -Dspring-boot.run.profiles=preprod
```

## API Routes

### Patient Command Operations
- **Path**: `/api/v1/patients/**`
- **Methods**: POST, PUT, DELETE
- **Target**: Patient Command Service (Port 8081)
- **Authentication**: Required (JWT token)
- **Example**:
  ```bash
  curl -X POST http://localhost:9090/api/v1/patients \
    -H "Authorization: Bearer <jwt-token>" \
    -H "Content-Type: application/json" \
    -d '{"name":"John Doe","age":30}'
  ```

### Patient Query Operations
- **Path**: `/api/v1/patients/**`
- **Methods**: GET
- **Target**: Patient Query Service (Port 8082)
- **Authentication**: Required (JWT token)
- **Example**:
  ```bash
  curl -X GET http://localhost:9090/api/v1/patients/123 \
    -H "Authorization: Bearer <jwt-token>"
  ```

### Notification Operations
- **Path**: `/api/v1/notify/**`
- **Methods**: All HTTP methods
- **Target**: Notification Service (Port 8083)
- **Authentication**: Required (JWT token)
- **Example**:
  ```bash
  curl -X POST http://localhost:9090/api/v1/notify/send \
    -H "Authorization: Bearer <jwt-token>" \
    -H "Content-Type: application/json" \
    -d '{"recipient":"user@example.com","message":"Hello"}'
  ```

### Public Endpoints (No Authentication Required)
- `/auth/login` - User login
- `/auth/register` - User registration
- `/api/v1/patients` - Patient endpoints (currently configured as public)

## Authentication

### JWT Token Format

The gateway expects JWT tokens in the `Authorization` header with the `Bearer` prefix:

```
Authorization: Bearer <jwt-token>
```

### Token Validation

The `JwtAuthenticationFilter` performs the following validation:
1. Checks for presence of Authorization header
2. Validates Bearer token format
3. Validates JWT signature using configured secret
4. Checks token expiration
5. Extracts username from token subject

### User Context Propagation

After successful authentication, the gateway:
- Extracts the username from the JWT token
- Adds the username to the `X-User` header
- Forwards the request to the appropriate microservice

## Security Considerations

⚠️ **Important Security Notes**:

1. **JWT Secret**: The default JWT secret keys in configuration files are for development only. Change these in production environments.
2. **HTTPS**: Use HTTPS in production to secure token transmission.
3. **Secret Management**: Use environment variables or secret management systems (e.g., Vault, AWS Secrets Manager) for production secrets.
4. **Token Expiration**: Implement appropriate token expiration times.
5. **Public Paths**: Review and update the `isPublicPath()` method in `JwtAuthenticationFilter` to match your authentication requirements.

## Testing

### Run Tests

```bash
# Using Maven wrapper
./mvnw test

# Or using system Maven
mvn test
```

### Test Coverage

The project includes basic Spring Boot tests. Consider adding:
- Unit tests for JWT validation
- Integration tests for routing
- Load testing for gateway performance

## Troubleshooting

### Common Issues

1. **Connection Refused**: Ensure backend microservices are running on configured ports.
2. **401 Unauthorized**: Check JWT token format and validity.
3. **Port Already in Use**: Change the server port in the appropriate configuration file.

### Logging

Enable debug logging for troubleshooting:

```yaml
logging:
  level:
    org.springframework.cloud.gateway: DEBUG
    com.api_gataway: DEBUG
```

## Dependencies

Key dependencies include:
- `spring-cloud-starter-gateway`: Core Spring Cloud Gateway functionality
- `jjwt-api`, `jjwt-impl`, `jjwt-jackson`: JWT token processing
- `lombok`: Reduce boilerplate code
- `spring-boot-starter-test`: Testing framework

## Future Enhancements

- Rate limiting
- Circuit breaker pattern
- Request/response logging
- API documentation (Swagger/OpenAPI)
- Metrics and monitoring (Prometheus, Grafana)
- Distributed tracing (Zipkin, Sleuth)
- OAuth2/OIDC integration
- Dynamic route configuration

## License

This project is part of a healthcare patient management system. Please refer to your organization's licensing terms.

## Contact

For questions or support, please contact the development team.
