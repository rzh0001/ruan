# Project Structure & Organization

## Module Architecture

The project follows a **modular monolith** pattern with clear separation of concerns:

```
ruan/ (root)
├── ruan-commons/           # Shared infrastructure & utilities
├── ruan-modules/           # Business modules
│   ├── ruan-module-system/     # User management & RBAC
│   ├── ruan-module-job/        # Job scheduling & management
│   ├── ruan-module-message/    # Email & notifications
│   ├── ruan-module-binance/    # Cryptocurrency integration
│   └── ruan-module-generator/  # Code generation tools
└── ruan-starter/           # Application entry point
```

## Package Structure Convention

All modules follow the `com.ruanzh` base package with consistent sub-package organization:

```
com.ruanzh.{module}/
├── annotation/         # Custom annotations
├── config/            # Configuration classes
├── constant/          # Constants & enums
├── controller/        # REST controllers
├── dao/              # Data access (MyBatis mappers)
├── entity/           # JPA entities & DTOs
│   └── dto/          # Data Transfer Objects (CR/UR suffixes)
├── enums/            # Enumeration types
├── event/            # Application events & listeners
├── service/          # Business logic interfaces
│   └── impl/         # Service implementations
└── util/             # Module-specific utilities
```

## Key Architectural Patterns

### 1. Base Classes & Inheritance
- **BaseEntity**: Common fields (id, created, updated, version)
- **BaseController**: Standard CRUD operations
- **BaseCurdController**: Enhanced CRUD with validation
- **AbstractQuartzJob**: Template for scheduled tasks

### 2. DTO Naming Convention
- **CR (Create Request)**: For entity creation
- **UR (Update Request)**: For entity updates
- Example: `SysAccountCR`, `SysAccountUR`

### 3. Service Layer Pattern
- Interface + Implementation separation
- Services in `service/` package, implementations in `service/impl/`
- Example: `SysAccountService` → `SysAccountServiceImpl`

### 4. Data Access Layer
- MyBatis-Flex mappers extending `BaseMapper<T>`
- APT-generated TableDef classes for type-safe queries
- Custom XML mappers in `src/main/resources/mapper/`

## Module Dependencies

### Dependency Flow
```
ruan-starter
    ├── ruan-module-system
    ├── ruan-module-job
    ├── ruan-module-message
    ├── ruan-module-binance
    └── ruan-module-generator
            ↓
        ruan-commons (shared by all)
```

### Commons Module Contents
- **base/**: Base classes for entities, controllers, mappers
- **common/**: Shared domain objects (LoginAccount)
- **constant/**: Application-wide constants
- **context/**: System context management
- **database/**: Database initialization
- **orm/**: MyBatis-Flex configuration & listeners
- **util/**: Utility classes (Redis, Password, Permission, etc.)
- **web/**: Web configuration, exception handling, response wrapping

## Configuration Structure

### Application Configuration
```
ruan-starter/src/main/resources/
├── application.yml           # Base configuration
├── application-dev.yml       # Development environment
├── application-test.yml      # Test environment
└── application-prod.yml      # Production environment
```

### Database Migrations
```
docs/database/
├── V1__init_binance_tables.sql
├── V2__split_balance_tables.sql
├── V3__fix_job_info_pk_and_data.sql
├── V4__add_funding_balance.sql
├── V5__create_permission_system.sql
└── task_configuration_examples.sql
```

## Code Generation Structure

### Templates Location
```
ruan-module-generator/src/main/resources/templates/code/
├── controller.tpl      # REST controller template
├── entity.tpl         # Entity class template
├── createDto.tpl      # Create DTO template
├── updateDto.tpl      # Update DTO template
├── service.tpl        # Service interface template
├── serviceImpl.tpl    # Service implementation template
├── mapper.tpl         # MyBatis mapper template
└── mapperXml.tpl      # MyBatis XML template
```

## Task Architecture

### Job Module Structure
```
ruan-module-job/
├── config/JobRunner.java          # Job initialization
├── controller/                    # Job management APIs
├── entity/JobInfo.java           # Job configuration entity
├── entity/JobLog.java            # Job execution logs
├── factory/TaskFactory.java      # Task instance creation
├── manager/TaskManager.java      # Task lifecycle management
└── util/AbstractQuartzJob.java   # Base class for all tasks
```

### Task Implementation Pattern
All scheduled tasks extend `AbstractQuartzJob` and follow this structure:
```java
@Component("taskBeanName")
public class CustomTask extends AbstractQuartzJob {
    @Override
    protected void execute() { /* business logic */ }
    
    @Override
    protected String getTaskName() { return "Task Display Name"; }
}
```

## File Organization Rules

### 1. Resource Files
- **Static resources**: Not applicable (backend-only)
- **Templates**: In respective module's `resources/templates/`
- **Configuration**: YAML files in `ruan-starter/resources/`
- **Database scripts**: In `docs/database/`

### 2. Generated Code Location
- **Entities**: `{module}/entity/`
- **DTOs**: `{module}/entity/dto/`
- **Mappers**: `{module}/dao/`
- **Services**: `{module}/service/` and `{module}/service/impl/`

### 3. Documentation Structure
```
docs/
├── database/              # Database-related documentation
│   ├── README.md         # Database setup guide
│   ├── TASK_1_SUMMARY.md # Task summaries
│   └── *.sql            # Migration scripts
└── task_architecture.md  # Task system documentation
```

## Development Workflow

### 1. Adding New Modules
1. Create under `ruan-modules/`
2. Add to parent `pom.xml` modules section
3. Follow package structure convention
4. Add dependency in `ruan-starter`

### 2. Creating New Entities
1. Define entity in `{module}/entity/`
2. Create DTOs in `{module}/entity/dto/`
3. Generate mapper with code generator
4. Implement service layer
5. Add controller if needed

### 3. Database Changes
1. Create migration script in `docs/database/`
2. Follow naming: `V{number}__{description}.sql`
3. Update entity classes accordingly
4. Regenerate TableDef classes via APT