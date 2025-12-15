# Technology Stack & Build System

## Build System

**Maven Multi-Module Project** with Spring Boot 3.5.7 parent

### Common Build Commands

```bash
# Clean and compile all modules
mvn clean compile

# Run tests
mvn test

# Package application (skip tests for faster builds)
mvn clean package -DskipTests

# Run the application
java -jar ruan-starter/target/ruan-starter-1.0.jar --spring.profiles.active=dev

# Run with specific profile
java -jar ruan-starter/target/ruan-starter-1.0.jar --spring.profiles.active=prod
```

## Core Technology Stack

### Framework & Runtime
- **Java**: 25 (Latest LTS features)
- **Spring Boot**: 3.5.7
- **Spring Framework**: Web, AOP, Data Redis
- **Maven**: Multi-module build system

### Database & Persistence
- **MyBatis-Flex**: 1.11.3 (Modern MyBatis enhancement with APT code generation)
- **MySQL Connector**: 9.4.0
- **HikariCP**: High-performance connection pool
- **Flyway**: Database migration (via SQL scripts in `docs/database/`)

### Security & Authentication
- **Sa-Token**: 1.44.0 (Lightweight authentication framework)
- **Sa-Token Redis**: Session storage in Redis
- **Jakarta Validation**: 3.0.2 with Hibernate Validator 8.0.1

### Job Scheduling
- **Quartz**: JDBC-based distributed scheduling
- **Custom Task Architecture**: AbstractQuartzJob base class for all scheduled tasks

### Messaging & Templates
- **Spring Boot Mail**: Email sending
- **Enjoy Template Engine**: 5.1.3 (JFinal template engine for emails)

### Development Tools
- **Lombok**: 1.18.42 (Code generation)
- **MapStruct-Plus**: 1.5.0 (Object mapping with enhanced features)
- **Hutool**: 5.8.41 (Comprehensive Java utility library)
- **Guava**: 33.5.0-jre (Google core libraries)

### API & Documentation
- **SpringDoc OpenAPI**: 2.8.14 (Swagger UI integration)
- **Jackson**: JSON serialization with custom date/time formatting

### External Integrations
- **Binance Connector Java**: 3.3.0 (Spot trading API)
- **Binance Futures Connector**: 3.0.3 (Futures trading API)

## Configuration Requirements

### Annotation Processing
The project requires specific annotation processors for code generation:
- MyBatis-Flex Processor (generates TableDef classes)
- Lombok (generates getters/setters/constructors)
- MapStruct-Plus Processor (generates mapping implementations)

### Environment Profiles
- `application-dev.yml`: Development environment
- `application-test.yml`: Testing environment  
- `application-prod.yml`: Production environment
- `application-me.yml`: Personal development (gitignored)

### Database Setup
1. Run Flyway migrations from `docs/database/V*.sql`
2. Configure Quartz tables with `QRTZ_` prefix
3. Initialize job configurations from `docs/database/task_configuration_examples.sql`

## Performance Considerations

### Server Configuration
- **Tomcat**: Max 800 threads, 8192 connections
- **Connection Pool**: HikariCP with optimized settings
- **Compression**: HTTP response compression enabled
- **Caching**: Caffeine local cache + Redis distributed cache

### Database Optimization
- Use MyBatis-Flex query builders for type-safe queries
- Leverage APT-generated TableDef classes for compile-time safety
- Connection pooling with HikariCP for optimal performance