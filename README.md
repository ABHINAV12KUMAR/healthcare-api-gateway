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

### Architecture Diagram

```mermaid
graph TB
    Client[Client Application]
    Gateway[API Gateway<br/>Port: 9090]
    
    subgraph "Gateway Components"
        Config[GatewayConfig]
        Filter[JwtAuthenticationFilter]
        Util[JwtUtil]
    end
    
    Command[Patient Command Service<br/>Port: 8081]
    Query[Patient Query Service<br/>Port: 8082]
    Notification[Notification Service<br/>Port: 8083]
    
    Client -->|HTTP Request| Gateway
    Gateway --> Config
    Gateway --> Filter
    Filter --> Util
    Gateway -->|POST/PUT/DELETE<br/>/api/v1/patients/**| Command
    Gateway -->|GET<br/>/api/v1/patients/**| Query
    Gateway -->|All Methods<br/>/api/v1/notify/**| Notification
    
    style Gateway fill:#4CAF50,color:#fff
    style Config fill:#2196F3,color:#fff
    style Filter fill:#FF9800,color:#fff
    style Util fill:#9C27B0,color:#fff
    style Command fill:#E91E63,color:#fff
    style Query fill:#00BCD4,color:#fff
    style Notification fill:#FF5722,color:#fff
```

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

## Package Details

### config Package

The `config` package contains the `GatewayConfig` class, which is the core configuration class for the API Gateway.

#### GatewayConfig.java

**Purpose**: Defines all routing rules and service endpoints for the gateway.

**Key Responsibilities**:
- **Route Definition**: Configures how incoming requests are routed to backend microservices
- **Service URL Management**: Loads service URLs from configuration files using `@Value` annotations
- **Filter Integration**: Applies the JWT authentication filter to protected routes

**Route Configurations**:

1. **Patient Command Service Route**
   - **Path Pattern**: `/api/v1/patients/**`
   - **HTTP Methods**: POST, PUT, DELETE (write operations)
   - **Filter**: JWT Authentication Filter applied
   - **Target**: Command Service URL (configurable via `services.command-service`)

2. **Patient Query Service Route**
   - **Path Pattern**: `/api/v1/patients/**`
   - **HTTP Methods**: GET (read operations)
   - **Filter**: JWT Authentication Filter applied
   - **Target**: Query Service URL (configurable via `services.query-service`)

3. **Notification Service Route**
   - **Path Pattern**: `/api/v1/notify/**`
   - **HTTP Methods**: All methods
   - **Filter**: JWT Authentication Filter applied
   - **Target**: Notification Service URL (configurable via `services.notification-service`)

**Configuration Properties**:
- `services.command-service`: URL of the patient command service
- `services.query-service`: URL of the patient query service
- `services.notification-service`: URL of the notification service

**CQRS Pattern Implementation**: The configuration separates write operations (POST, PUT, DELETE) to the command service and read operations (GET) to the query service, implementing the Command Query Responsibility Segregation pattern.

### Request Flow Diagram

```mermaid
sequenceDiagram
    participant Client as Client Application
    participant Gateway as API Gateway
    participant Config as GatewayConfig
    participant Filter as JwtAuthenticationFilter
    participant Util as JwtUtil
    participant Service as Backend Service

    Client->>Gateway: HTTP Request with JWT Token
    Gateway->>Config: Route Lookup
    Config-->>Gateway: Route Configuration
    Gateway->>Filter: Apply Filter
    Filter->>Filter: Check Public Path
    alt Public Path
        Filter-->>Gateway: Skip Authentication
    else Protected Path
        Filter->>Filter: Extract Authorization Header
        Filter->>Util: validateToken(token)
        Util->>Util: Parse & Validate JWT
        Util-->>Filter: Validation Result
        alt Valid Token
            Filter->>Util: extractUsername(token)
            Util-->>Filter: Username
            Filter->>Filter: Add X-User Header
            Filter-->>Gateway: Authenticated Request
        else Invalid Token
            Filter-->>Client: 401 Unauthorized
        end
    end
    Gateway->>Service: Forward Request
    Service-->>Gateway: Response
    Gateway-->>Client: HTTP Response
```

### filter Package

The `filter` package contains the `JwtAuthenticationFilter` class, which implements custom gateway filtering logic for authentication.

#### JwtAuthenticationFilter.java

**Purpose**: Intercepts incoming requests to validate JWT tokens and propagate user context to downstream services.

**Key Responsibilities**:
- **Public Path Detection**: Identifies endpoints that don't require authentication
- **Token Extraction**: Extracts JWT tokens from the Authorization header
- **Token Validation**: Validates JWT token signature and expiration
- **User Context Propagation**: Adds authenticated user information to request headers
- **Access Control**: Blocks unauthorized requests with 401 status

**Filter Execution Flow**:

```mermaid
flowchart TD
    Start[Incoming Request] --> CheckPath{Is Public Path?}
    CheckPath -->|Yes| Forward[Forward to Service]
    CheckPath -->|No| CheckHeader{Has Authorization Header?}
    CheckHeader -->|No| Unauthorized1[Return 401 Unauthorized]
    CheckHeader -->|Yes| CheckBearer{Starts with Bearer?}
    CheckBearer -->|No| Unauthorized2[Return 401 Unauthorized]
    CheckBearer -->|Yes| ExtractToken[Extract Token]
    ExtractToken --> ValidateToken{Validate Token?}
    ValidateToken -->|Invalid/Expired| Unauthorized3[Return 401 Unauthorized]
    ValidateToken -->|Valid| ExtractUser[Extract Username]
    ExtractUser --> AddHeader[Add X-User Header]
    AddHeader --> Forward
    
    style Start fill:#E3F2FD
    style Forward fill:#C8E6C9
    style Unauthorized1 fill:#FFCDD2
    style Unauthorized2 fill:#FFCDD2
    style Unauthorized3 fill:#FFCDD2
    style ExtractToken fill:#FFF9C4
    style ExtractUser fill:#FFF9C4
    style AddHeader fill:#FFF9C4
```

1. **Path Check**: Determines if the request path is public (no authentication required)
   - Public paths: `/auth/login`, `/auth/register`, `/api/v1/patients`

2. **Authorization Header Check**: Verifies presence of Authorization header
   - Must be in format: `Bearer <token>`

3. **Token Validation**: Uses `JwtUtil` to validate the token
   - Checks token signature
   - Verifies token is not expired

4. **Username Extraction**: Extracts username from token subject

5. **Request Modification**: Adds `X-User` header with username to the request

6. **Request Forwarding**: Passes the modified request to the next filter or service

**Public Path Method**:
```java
private boolean isPublicPath(String path) {
    return path.contains("/auth/login")
            || path.contains("/auth/register")
            || path.startsWith("/api/v1/patients");
}
```

**Security Behavior**:
- Returns `401 Unauthorized` if:
  - Authorization header is missing
  - Token doesn't start with "Bearer "
  - Token is invalid or expired

### util Package

The `util` package contains the `JwtUtil` class, which provides utility functions for JWT token operations.

#### JwtUtil.java

**Purpose**: Provides methods for parsing, validating, and extracting information from JWT tokens.

**Key Responsibilities**:
- **Key Generation**: Creates cryptographic signing keys from the configured secret
- **Token Parsing**: Parses JWT tokens and extracts claims
- **Claim Extraction**: Extracts specific information (username, expiration) from tokens
- **Token Validation**: Validates token integrity and expiration

**Methods**:

```mermaid
flowchart TD
    Token[JWT Token] --> getSigningKey[getSigningKey]
    Token --> extractAllClaims[extractAllClaims]
    
    getSigningKey -->|Converts secret string| SecretKey[SecretKey Object]
    SecretKey --> extractAllClaims
    
    extractAllClaims -->|Parses & Validates| Claims[Claims Object]
    Claims --> extractUsername[extractUsername]
    Claims --> extractExpiration[extractExpiration]
    
    extractUsername -->|getSubject| Username[Username String]
    extractExpiration -->|getExpiration| Expiration[Expiration Date]
    
    Expiration --> isTokenExpired[isTokenExpired]
    isTokenExpired -->|Compare with current date| Expired{Is Expired?}
    
    Expired -->|Yes| validateToken[validateToken]
    Expired -->|No| validateToken
    validateToken -->|Catch exceptions| Valid{Valid?}
    
    style Token fill:#E3F2FD
    style SecretKey fill:#FFF9C4
    style Claims fill:#C8E6C9
    style Username fill:#C8E6C9
    style Expiration fill:#C8E6C9
    style Valid fill:#C8E6C9
```

1. **getSigningKey()**
   - Converts the configured secret key string into a cryptographic key
   - Uses HMAC-SHA algorithm for signing
   - Encodes secret using UTF-8 charset
   - Returns: `SecretKey` object for JWT operations

2. **extractAllClaims(String token)**
   - Parses the JWT token and extracts all claims
   - Validates the token signature using the signing key
   - Returns: `Claims` object containing all token data

3. **extractUsername(String token)**
   - Extracts the subject claim from the token
   - The subject typically contains the username/user ID
   - Returns: String representing the username

4. **extractExpiration(String token)**
   - Extracts the expiration date from the token
   - Returns: `Date` object representing when the token expires

5. **isTokenExpired(String token)**
   - Checks if the token has expired
   - Compares expiration date with current date
   - Returns: `true` if expired, `false` otherwise

6. **validateToken(String token)**
   - Comprehensive token validation
   - Checks if token is not expired
   - Catches any parsing/validation exceptions
   - Returns: `true` if valid, `false` if invalid or expired

**Configuration**:
- Uses `@Value("${jwt.secret}")` to inject the JWT secret key from configuration
- The secret key must be the same across all services in the system

**Error Handling**:
- The `validateToken` method catches all exceptions and returns `false`
- This ensures graceful handling of malformed or tampered tokens

**JWT Library**: Uses the JJWT (Java JWT) library for token operations:
- `io.jsonwebtoken.Jwts`: Core JWT parsing and building
- `io.jsonwebtoken.Claims`: JWT claims representation
- `io.jsonwebtoken.security.Keys`: Cryptographic key generation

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
