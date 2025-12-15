# Product Overview

## Ruan - Enterprise Java Application Platform

Ruan is a comprehensive enterprise-grade Java application platform built with Spring Boot 3.5.7 and Java 25. The system provides a modular architecture for building scalable business applications with integrated user management, job scheduling, messaging, and cryptocurrency trading capabilities.

### Core Features

- **System Management**: Complete user authentication, authorization, and RBAC (Role-Based Access Control) system using Sa-Token
- **Job Scheduling**: Quartz-based distributed job scheduling with web management interface
- **Message System**: Email templating and notification system with Enjoy template engine
- **Binance Integration**: Cryptocurrency trading data synchronization and account management
- **Code Generation**: Automated code generation for entities, DTOs, controllers, and services
- **Permission System**: Fine-grained data permissions with department-level access control

### Target Use Cases

- Financial trading platforms requiring real-time data synchronization
- Enterprise applications needing robust user management and permissions
- Systems requiring scheduled data processing and reporting
- Multi-tenant applications with department-based data isolation

### Architecture Philosophy

The platform follows a modular monolith approach, allowing for clear separation of concerns while maintaining deployment simplicity. Each module can be developed and tested independently while sharing common infrastructure components.