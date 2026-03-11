# Job Posting API

A production-ready RESTful API for managing job postings, built with **Spring Boot 3.2**, **Java 17**, and **MongoDB**. This application demonstrates enterprise-grade architecture with optimistic locking for concurrency control, comprehensive validation, and robust error handling.

## 📋 Table of Contents

- [Features](#features)
- [Architecture Overview](#architecture-overview)
- [High-Level Design (HLD)](#high-level-design-hld)
- [Low-Level Design (LLD)](#low-level-design-lld)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [API Documentation](#api-documentation)
- [API Endpoints](#api-endpoints)
- [Example Requests](#example-requests)
- [Concurrency Control](#concurrency-control)
- [Error Handling](#error-handling)
- [Performance & Scalability](#performance--scalability)
- [Project Structure](#project-structure)

---

## ✨ Features

- **Complete CRUD Operations** - Create, Read, Update, and Delete job postings
- **Optimistic Locking** - Prevents lost updates in concurrent scenarios using version-based locking
- **Pagination Support** - Efficient data retrieval with configurable page size
- **Input Validation** - Bean Validation (JSR-380) with detailed error messages
- **Global Exception Handling** - Consistent error responses across all endpoints
- **Audit Trails** - Automatic tracking of creation and modification timestamps
- **OpenAPI/Swagger Documentation** - Interactive API documentation
- **Docker Support** - Easy MongoDB setup with Docker Compose
- **Health Monitoring** - Spring Boot Actuator endpoints for application health

---

## 🏗️ Architecture Overview

The application follows a **layered architecture** pattern with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────────┐
│                     Client Layer                             │
│              (REST Clients, Web UI, Mobile)                  │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│                   API/Controller Layer                       │
│  - REST endpoints                                            │
│  - Request/Response DTOs                                     │
│  - Input validation                                          │
│  - OpenAPI documentation                                     │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│                    Service Layer                             │
│  - Business logic                                            │
│  - Transaction management                                    │
│  - Concurrency control                                       │
│  - DTO ↔ Entity mapping                                      │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│                  Repository Layer                            │
│  - Data access abstraction                                   │
│  - Spring Data MongoDB                                       │
│  - Query methods                                             │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│                    MongoDB Database                          │
│  - Document storage                                          │
│  - Indexing                                                  │
│  - Persistence                                               │
└─────────────────────────────────────────────────────────────┘

         Cross-Cutting Concerns (Applied to all layers)
┌─────────────────────────────────────────────────────────────┐
│  - Exception Handling    - Logging    - Validation          │
│  - Auditing             - Monitoring  - Configuration        │
└─────────────────────────────────────────────────────────────┘
```

---

## 🎯 High-Level Design (HLD)

### System Components

#### 1. **API Layer** (`controller` package)
- **Purpose**: Exposes RESTful endpoints for job posting operations
- **Endpoints**: `/api/v1/job-postings`
- **Responsibilities**:
  - HTTP request/response handling
  - Input validation using Bean Validation
  - DTO transformation
  - OpenAPI documentation annotations
- **Key Classes**: `JobPostingController`

#### 2. **Service Layer** (`service` package)
- **Purpose**: Encapsulates business logic and orchestrates operations
- **Responsibilities**:
  - Job posting lifecycle management (DRAFT → PUBLISHED → ARCHIVED)
  - Optimistic locking enforcement
  - Transaction boundary management
  - Business rule validation
- **Key Classes**: `JobPostingService`, `JobPostingServiceImpl`

#### 3. **Repository Layer** (`repository` package)
- **Purpose**: Data access abstraction using Spring Data MongoDB
- **Responsibilities**:
  - CRUD operations
  - Query execution
  - Pagination support
- **Key Classes**: `JobPostingRepository`

#### 4. **Domain Model** (`domain` package)
- **Purpose**: Core business entities
- **Key Classes**:
  - `JobPosting` - Main aggregate root with version field
  - `JobStatus` - Enum (DRAFT, PUBLISHED, ARCHIVED)
  - `EmploymentType` - Enum (FULL_TIME, PART_TIME, CONTRACT, etc.)

#### 5. **DTOs** (`dto` package)
- **Purpose**: Data transfer objects for API contracts
- **Key Classes**:
  - `CreateJobPostingRequest` - Creation payload
  - `UpdateJobPostingRequest` - Update payload with version
  - `JobPostingResponse` - API response model

#### 6. **Exception Handling** (`exception` package)
- **Purpose**: Centralized error handling
- **Key Classes**:
  - `GlobalExceptionHandler` - @RestControllerAdvice
  - `JobNotFoundException` - 404 errors
  - `ConcurrentUpdateException` - 409 conflicts
  - `ApiError` - Standardized error response

#### 7. **Configuration** (`config` package)
- **Purpose**: Application configuration
- **Key Classes**:
  - `MongoConfig` - MongoDB auditing configuration
  - `OpenApiConfig` - Swagger/OpenAPI setup

### Data Flow

```
1. Client Request
   ↓
2. Controller validates input (Bean Validation)
   ↓
3. Controller calls Service layer
   ↓
4. Service applies business logic
   ↓
5. Service calls Repository
   ↓
6. Repository interacts with MongoDB
   ↓
7. Response flows back through layers
   ↓
8. Controller returns HTTP response
```

### Concurrency Strategy

The application uses **Optimistic Locking** to handle concurrent updates:

1. Each `JobPosting` has a `@Version` field
2. MongoDB automatically increments version on each update
3. If two clients try to update the same entity:
   - First update succeeds (version increments)
   - Second update fails with `OptimisticLockingFailureException`
   - Client receives HTTP 409 CONFLICT
   - Client must refresh and retry with new version

---

## 🔍 Low-Level Design (LLD)

### Domain Model Details

#### JobPosting Entity
```java
@Document(collection = "job_postings")
public class JobPosting {
    @Id
    private String id;                    // MongoDB ObjectId
    
    // Core attributes
    private String title;                 // Max 200 chars
    private String description;           // Max 10,000 chars
    private String companyName;           // Max 200 chars
    private String location;              // Max 200 chars
    private EmploymentType employmentType; // Enum
    
    // Salary information
    private BigDecimal salaryMin;         // Min >= 0
    private BigDecimal salaryMax;         // Max >= 0
    private String currency;              // Max 10 chars (e.g., "USD")
    
    // Metadata
    private List<String> tags;            // Each tag max 100 chars
    private JobStatus status;             // DRAFT, PUBLISHED, ARCHIVED
    
    // Audit fields
    @CreatedDate
    private Instant createdAt;            // Auto-populated
    
    @LastModifiedDate
    private Instant updatedAt;            // Auto-updated
    
    // Concurrency control
    @Version
    private Long version;                 // Optimistic locking
}
```

#### Enums

**JobStatus**:
- `DRAFT` - Initial state, not visible to public
- `PUBLISHED` - Active and visible
- `ARCHIVED` - No longer active

**EmploymentType**:
- `FULL_TIME`, `PART_TIME`, `CONTRACT`, `TEMPORARY`, `INTERNSHIP`, `FREELANCE`

### API Contract Details

#### Create Job Posting
```
POST /api/v1/job-postings
Content-Type: application/json

Request Body: CreateJobPostingRequest
- All fields required except salaryMin, salaryMax, currency, tags
- Status automatically set to DRAFT
- Version automatically initialized

Response: 201 Created
- Returns JobPostingResponse with generated ID and version
```

#### Get Job Posting
```
GET /api/v1/job-postings/{id}

Response: 200 OK
- Returns JobPostingResponse
- 404 if not found
```

#### List Job Postings
```
GET /api/v1/job-postings?page=0&size=20

Response: 200 OK
- Returns Page<JobPostingResponse>
- Includes pagination metadata (totalElements, totalPages, etc.)
```

#### Update Job Posting
```
PUT /api/v1/job-postings/{id}
Content-Type: application/json

Request Body: UpdateJobPostingRequest
- Must include current version number
- All fields required

Response: 200 OK
- Returns updated JobPostingResponse with incremented version
- 404 if not found
- 409 if version mismatch (concurrent update)
```

#### Delete Job Posting
```
DELETE /api/v1/job-postings/{id}

Response: 204 No Content
- 404 if not found
```

### Mapper Logic

**JobPostingMapper** provides static methods for transformations:

1. `fromCreateRequest(CreateJobPostingRequest)` → `JobPosting`
   - Maps all fields from request
   - Sets status to DRAFT
   - ID and version are null (MongoDB will generate)

2. `applyUpdate(JobPosting, UpdateJobPostingRequest)` → void
   - Updates all fields including status
   - **Critical**: Sets version from request for optimistic locking
   - MongoDB will validate version on save

3. `toResponse(JobPosting)` → `JobPostingResponse`
   - Maps all fields including audit timestamps
   - Includes current version for client to use in updates

### Database Indexes (Recommended)

```javascript
// MongoDB indexes for performance
db.job_postings.createIndex({ "status": 1 })
db.job_postings.createIndex({ "companyName": 1 })
db.job_postings.createIndex({ "location": 1 })
db.job_postings.createIndex({ "employmentType": 1 })
db.job_postings.createIndex({ "tags": 1 })
db.job_postings.createIndex({ "createdAt": -1 })
db.job_postings.createIndex({ "status": 1, "createdAt": -1 }) // Compound
```

---

## 🛠️ Technology Stack

| Component | Technology | Version |
|-----------|-----------|---------|
| Language | Java | 17 |
| Framework | Spring Boot | 3.2.0 |
| Database | MongoDB | 7.0 |
| Build Tool | Maven | 3.9+ |
| API Documentation | SpringDoc OpenAPI | 2.3.0 |
| Validation | Jakarta Validation | 3.0 |
| Mapping | MapStruct | 1.5.5 |
| Containerization | Docker | 24.0+ |

### Key Dependencies

- **spring-boot-starter-web** - REST API support
- **spring-boot-starter-data-mongodb** - MongoDB integration
- **spring-boot-starter-validation** - Bean Validation
- **spring-boot-starter-actuator** - Health monitoring
- **springdoc-openapi-starter-webmvc-ui** - OpenAPI/Swagger
- **lombok** - Boilerplate reduction
- **mapstruct** - DTO mapping

---

## 📦 Prerequisites

- **Java 17** or higher
- **Maven 3.9+**
- **MongoDB 7.0+** (or use Docker Compose)
- **Docker & Docker Compose** (optional, for containerized MongoDB)

---

## 🚀 Getting Started

### Option 1: Using Docker Compose (Recommended)

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd job-posting-api
   ```

2. **Start MongoDB with Docker Compose**
   ```bash
   docker-compose up -d
   ```
   
   This starts:
   - MongoDB on `localhost:27017`
   - Mongo Express (Web UI) on `localhost:8081`

3. **Build the application**
   ```bash
   mvn clean install
   ```

4. **Run the application**
   ```bash
   mvn spring-boot:run
   ```

5. **Access the application**
   - API: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - API Docs: `http://localhost:8080/api-docs`
   - Mongo Express: `http://localhost:8081` (admin/admin123)

### Option 2: Using Local MongoDB

1. **Install and start MongoDB locally**
   ```bash
   # macOS
   brew install mongodb-community@7.0
   brew services start mongodb-community@7.0
   
   # Linux
   sudo systemctl start mongod
   
   # Windows
   net start MongoDB
   ```

2. **Update configuration** (if needed)
   
   Edit `src/main/resources/application.yml`:
   ```yaml
   spring:
     data:
       mongodb:
         uri: mongodb://localhost:27017/job_posting_db
   ```

3. **Build and run**
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

### Verify Installation

```bash
# Check application health
curl http://localhost:8080/actuator/health

# Expected response:
# {"status":"UP"}
```

---

## 📚 API Documentation

### Interactive Documentation

Once the application is running, access the interactive Swagger UI:

**URL**: `http://localhost:8080/swagger-ui.html`

Features:
- Try out all API endpoints
- View request/response schemas
- See validation rules
- Test with sample data

### OpenAPI Specification

Raw OpenAPI JSON specification:

**URL**: `http://localhost:8080/api-docs`

---

## 🔌 API Endpoints

### Base URL
```
http://localhost:8080/api/v1/job-postings
```

### Endpoints Summary

| Method | Endpoint | Description | Status Codes |
|--------|----------|-------------|--------------|
| POST | `/api/v1/job-postings` | Create new job posting | 201, 400 |
| GET | `/api/v1/job-postings/{id}` | Get job posting by ID | 200, 404 |
| GET | `/api/v1/job-postings` | List all job postings (paginated) | 200 |
| PUT | `/api/v1/job-postings/{id}` | Update job posting | 200, 400, 404, 409 |
| DELETE | `/api/v1/job-postings/{id}` | Delete job posting | 204, 404 |

---

## 📝 Example Requests

### 1. Create Job Posting

```bash
curl -X POST http://localhost:8080/api/v1/job-postings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Senior Java Developer",
    "description": "We are looking for an experienced Java developer to join our team. Must have 5+ years of experience with Spring Boot and microservices.",
    "companyName": "Tech Corp",
    "location": "San Francisco, CA",
    "employmentType": "FULL_TIME",
    "salaryMin": 120000,
    "salaryMax": 180000,
    "currency": "USD",
    "tags": ["java", "spring-boot", "microservices", "kubernetes"]
  }'
```

**Response (201 Created)**:
```json
{
  "id": "65a1b2c3d4e5f6g7h8i9j0k1",
  "title": "Senior Java Developer",
  "description": "We are looking for an experienced Java developer...",
  "companyName": "Tech Corp",
  "location": "San Francisco, CA",
  "employmentType": "FULL_TIME",
  "salaryMin": 120000,
  "salaryMax": 180000,
  "currency": "USD",
  "tags": ["java", "spring-boot", "microservices", "kubernetes"],
  "status": "DRAFT",
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T10:30:00Z",
  "version": 0
}
```

### 2. Get Job Posting by ID

```bash
curl http://localhost:8080/api/v1/job-postings/65a1b2c3d4e5f6g7h8i9j0k1
```

### 3. List Job Postings (Paginated)

```bash
# First page with 10 items
curl "http://localhost:8080/api/v1/job-postings?page=0&size=10"

# Second page
curl "http://localhost:8080/api/v1/job-postings?page=1&size=10"
```

**Response**:
```json
{
  "content": [
    {
      "id": "65a1b2c3d4e5f6g7h8i9j0k1",
      "title": "Senior Java Developer",
      ...
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10
  },
  "totalElements": 25,
  "totalPages": 3,
  "last": false,
  "first": true
}
```

### 4. Update Job Posting

**Important**: Must include the current `version` to prevent lost updates!

```bash
curl -X PUT http://localhost:8080/api/v1/job-postings/65a1b2c3d4e5f6g7h8i9j0k1 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Senior Java Developer (Updated)",
    "description": "We are looking for an experienced Java developer...",
    "companyName": "Tech Corp",
    "location": "San Francisco, CA (Remote Available)",
    "employmentType": "FULL_TIME",
    "salaryMin": 130000,
    "salaryMax": 190000,
    "currency": "USD",
    "tags": ["java", "spring-boot", "microservices", "kubernetes", "remote"],
    "status": "PUBLISHED",
    "version": 0
  }'
```

**Response (200 OK)**:
```json
{
  "id": "65a1b2c3d4e5f6g7h8i9j0k1",
  "title": "Senior Java Developer (Updated)",
  "location": "San Francisco, CA (Remote Available)",
  "salaryMin": 130000,
  "salaryMax": 190000,
  "status": "PUBLISHED",
  "version": 1,
  ...
}
```

**Concurrent Update Scenario**:
If another client updated the job posting first, you'll receive:

```json
{
  "timestamp": "2024-01-15T10:35:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "Job posting 65a1b2c3d4e5f6g7h8i9j0k1 was modified by another request. Please refresh and retry."
}
```

### 5. Delete Job Posting

```bash
curl -X DELETE http://localhost:8080/api/v1/job-postings/65a1b2c3d4e5f6g7h8i9j0k1
```

**Response**: 204 No Content (empty body)

---

## 🔒 Concurrency Control

### Optimistic Locking Mechanism

The application uses **optimistic locking** to handle concurrent updates safely:

#### How It Works

1. **Version Field**: Each `JobPosting` has a `version` field annotated with `@Version`
2. **Read Operation**: Client retrieves job posting with current version (e.g., version=0)
3. **Update Attempt**: Client sends update request including the version they read
4. **Version Check**: MongoDB checks if the version matches the current database version
5. **Success**: If versions match, update succeeds and version increments (version=1)
6. **Conflict**: If versions don't match, `OptimisticLockingFailureException` is thrown

#### Example Scenario

```
Time  | Client A                    | Client B                    | Database
------|-----------------------------|-----------------------------|----------
T1    | GET /job-postings/123       |                             | version=0
      | Receives: version=0         |                             |
T2    |                             | GET /job-postings/123       | version=0
      |                             | Receives: version=0         |
T3    | PUT with version=0          |                             | version=0
      | ✓ Success                   |                             | version=1
T4    |                             | PUT with version=0          | version=1
      |                             | ✗ Conflict (409)            | version=1
      |                             | Must refresh and retry      |
```

#### Client Implementation Pattern

```javascript
// Pseudo-code for handling optimistic locking
async function updateJobPosting(id) {
  let retries = 3;
  
  while (retries > 0) {
    try {
      // 1. Fetch current version
      const job = await fetch(`/api/v1/job-postings/${id}`);
      
      // 2. Modify data
      job.title = "Updated Title";
      
      // 3. Send update with current version
      await fetch(`/api/v1/job-postings/${id}`, {
        method: 'PUT',
        body: JSON.stringify(job) // includes version
      });
      
      return; // Success
      
    } catch (error) {
      if (error.status === 409) {
        // Concurrent update detected, retry
        retries--;
        await sleep(100); // Brief delay
      } else {
        throw error; // Other error
      }
    }
  }
  
  throw new Error("Failed after retries");
}
```

---

## ⚠️ Error Handling

### Error Response Format

All errors return a consistent `ApiError` structure:

```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": [
    "title must not be blank",
    "salaryMin must be greater than or equal to 0"
  ]
}
```

### HTTP Status Codes

| Status | Meaning | When It Occurs |
|--------|---------|----------------|
| 200 | OK | Successful GET or PUT |
| 201 | Created | Successful POST |
| 204 | No Content | Successful DELETE |
| 400 | Bad Request | Validation failure |
| 404 | Not Found | Job posting doesn't exist |
| 409 | Conflict | Concurrent update (version mismatch) |
| 500 | Internal Server Error | Unexpected server error |

### Validation Rules

**CreateJobPostingRequest**:
- `title`: Required, max 200 characters
- `description`: Required, max 10,000 characters
- `companyName`: Required, max 200 characters
- `location`: Required, max 200 characters
- `employmentType`: Required, must be valid enum value
- `salaryMin`: Optional, must be >= 0
- `salaryMax`: Optional, must be >= 0
- `currency`: Optional, max 10 characters
- `tags`: Optional, each tag max 100 characters

**UpdateJobPostingRequest**:
- All fields from CreateJobPostingRequest
- `status`: Required, must be valid enum value
- `version`: Required, must match current database version

---

## 🚀 Performance & Scalability

### Performance Optimizations

1. **Pagination**
   - Default page size: 20
   - Prevents loading large datasets into memory
   - Configurable via query parameters

2. **Indexing Strategy**
   ```javascript
   // Recommended MongoDB indexes
   db.job_postings.createIndex({ "status": 1 })
   db.job_postings.createIndex({ "companyName": 1 })
   db.job_postings.createIndex({ "location": 1 })
   db.job_postings.createIndex({ "createdAt": -1 })
   db.job_postings.createIndex({ "status": 1, "createdAt": -1 })
   ```

3. **Connection Pooling**
   - Spring Data MongoDB manages connection pool automatically
   - Default pool size: 100 connections

4. **Read-Only Transactions**
   - GET operations use `@Transactional(readOnly = true)`
   - Optimizes database performance

### Scalability Considerations

#### Horizontal Scaling

The application is **stateless** and can be scaled horizontally:

- Deploy multiple instances behind a load balancer
- No session state stored in application
- All state persisted in MongoDB

#### Database Scaling

**MongoDB Scaling Options**:

1. **Replica Sets** (High Availability)
   ```yaml
   spring:
     data:
       mongodb:
         uri: mongodb://host1:27017,host2:27017,host3:27017/job_posting_db?replicaSet=rs0
   ```

2. **Sharding** (Horizontal Partitioning)
   - Shard by `companyName` or `location` for even distribution
   - Requires MongoDB sharded cluster setup

3. **Read Replicas**
   - Route read operations to secondary nodes
   - Reduces load on primary node

### Caching Strategy (Future Enhancement)

Consider adding Redis for caching:
- Cache frequently accessed job postings
- Cache paginated results
- Set appropriate TTL (Time To Live)

---

## 📁 Project Structure

```
job-posting-api/
├── src/
│   ├── main/
│   │   ├── java/com/example/jobposting/
│   │   │   ├── JobPostingApiApplication.java
│   │   │   ├── config/
│   │   │   │   ├── MongoConfig.java
│   │   │   │   └── OpenApiConfig.java
│   │   │   ├── controller/
│   │   │   │   └── JobPostingController.java
│   │   │   ├── domain/
│   │   │   │   ├── EmploymentType.java
│   │   │   │   ├── JobPosting.java
│   │   │   │   └── JobStatus.java
│   │   │   ├── dto/
│   │   │   │   ├── CreateJobPostingRequest.java
│   │   │   │   ├── JobPostingResponse.java
│   │   │   │   └── UpdateJobPostingRequest.java
│   │   │   ├── exception/
│   │   │   │   ├── ApiError.java
│   │   │   │   ├── ConcurrentUpdateException.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   └── JobNotFoundException.java
│   │   │   ├── mapper/
│   │   │   │   └── JobPostingMapper.java
│   │   │   ├── repository/
│   │   │   │   └── JobPostingRepository.java
│   │   │   └── service/
│   │   │       ├── JobPostingService.java
│   │   │       └── JobPostingServiceImpl.java
│   │   └── resources/
│   │       ├── application.yml
│   │       └── application.properties
│   └── test/
│       └── java/com/jobposting/api/
├── docker-compose.yml
├── pom.xml
└── README.md
```

---

## 🧪 Testing

### Running Tests

```bash
# Run all tests
mvn test

# Run with coverage
mvn clean test jacoco:report
```

### Test Categories

1. **Unit Tests** - Service layer logic
2. **Integration Tests** - Repository and database interactions
3. **API Tests** - Controller endpoints

---

## 📄 License

This project is licensed under the MIT License.

---

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

---

## 📧 Contact

For questions or support, please contact: shantanu.com

---

**Built with ❤️ using Spring Boot and MongoDB**
