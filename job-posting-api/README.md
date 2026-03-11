## Job Posting API

Job Posting CRUD REST API built with **Spring Boot 4** and **MongoDB**, demonstrating layered architecture, optimistic locking for concurrency control, validation, and global error handling.

### High-level design

- **API layer (`controller`)**: Exposes REST endpoints under `/api/v1/job-postings` for create, read (single + paginated list), update, and delete operations. Uses DTOs and bean validation to validate and decouple the HTTP contract from persistence.
- **Service layer (`service`)**: Encapsulates all business logic for job postings (creating drafts, updating, deleting, pagination) and orchestrates persistence interactions. It is the main abstraction used by controllers.
- **Persistence layer (`repository`, `domain`)**: Uses Spring Data MongoDB with `MongoRepository<JobPosting, String>`. `JobPosting` is a Mongo `@Document` that models the job posting aggregate (title, description, company, salary range, tags, status, timestamps, and a `@Version` field for optimistic locking).
- **Cross-cutting concerns**:
  - **Concurrency**: `@Version` on `JobPosting` combined with a client-supplied `version` field in `UpdateJobPostingRequest` enables optimistic locking. Conflicts are mapped to HTTP `409 CONFLICT` via `ConcurrentUpdateException` and `GlobalExceptionHandler`.
  - **Validation & errors**: Bean Validation on request DTOs, plus a `@RestControllerAdvice` that returns structured `ApiError` responses for validation failures, not-found, concurrency issues, and unexpected errors.
  - **Auditing**: `@EnableMongoAuditing` with `@CreatedDate` and `@LastModifiedDate` on `JobPosting` keeps `createdAt` and `updatedAt` timestamps automatically.

### Low-level design

- **Domain model**
  - `JobPosting` (in `domain`): MongoDB document with fields:
    - Identity: `id` (String), `version` (Long, `@Version`).
    - Core attributes: `title`, `description`, `companyName`, `location`, `employmentType` (`EmploymentType` enum), salary range (`salaryMin`, `salaryMax`, `currency`), `tags` (List of strings).
    - Lifecycle: `status` (`JobStatus` enum: `DRAFT`, `PUBLISHED`, `ARCHIVED`), `createdAt`, `updatedAt`.
  - Enums: `EmploymentType` (FULL_TIME, PART_TIME, CONTRACT, TEMPORARY, INTERNSHIP, FREELANCE), `JobStatus`.

- **DTOs & mapping**
  - `CreateJobPostingRequest`: fields required to create a draft job posting, with validation annotations (`@NotBlank`, `@Size`, `@Min`, etc.).
  - `UpdateJobPostingRequest`: same core fields, plus `status` and mandatory `version` used to enforce concurrency (client must send the version they last read).
  - `JobPostingResponse`: read model returned from API, including identifiers, timestamps, and `version`.
  - `JobPostingMapper`: static mapper that:
    - Builds a new `JobPosting` from `CreateJobPostingRequest` with a default `DRAFT` status.
    - Applies an `UpdateJobPostingRequest` to an existing `JobPosting` (including setting the incoming `version` so the next save participates in optimistic locking).
    - Converts `JobPosting` to `JobPostingResponse`.

- **Repository**
  - `JobPostingRepository` extends `MongoRepository<JobPosting, String>`; paging and basic CRUD are provided by Spring Data.

- **Service layer**
  - `JobPostingService` interface describes the use cases: `create`, `getById`, `list(Pageable)`, `update`, `delete`.
  - `JobPostingServiceImpl`:
    - `create`: maps request to domain, saves via repository, returns DTO.
    - `getById`: fetches by id or throws `JobNotFoundException`.
    - `list`: returns a `Page<JobPostingResponse>` using Spring Data pagination.
    - `update`: loads entity, applies update (including expected `version`), attempts save:
      - On `OptimisticLockingFailureException`, throws `ConcurrentUpdateException` so the client receives a `409` and can refresh.
    - `delete`: checks existence and deletes, throwing `JobNotFoundException` if missing.

- **API layer**
  - `JobPostingController` exposes:
    - `POST /api/v1/job-postings`: create.
    - `GET /api/v1/job-postings/{id}`: get by id.
    - `GET /api/v1/job-postings?page=&size=`: paginated list.
    - `PUT /api/v1/job-postings/{id}`: full update with optimistic locking via `version`.
    - `DELETE /api/v1/job-postings/{id}`: delete by id.
  - Uses `@Valid` to trigger validation and `PageRequest` for pagination.

- **Error handling & concurrency**
  - `GlobalExceptionHandler`:
    - Maps validation errors (`MethodArgumentNotValidException`) to `400 BAD REQUEST` with field-level messages.
    - Maps `JobNotFoundException` to `404 NOT FOUND`.
    - Maps `ConcurrentUpdateException` to `409 CONFLICT`.
    - Catches all other `Exception` as `500 INTERNAL SERVER ERROR`.
  - `ApiError` is the common error response structure: `timestamp`, `status`, `error`, `message`, `details`.

- **Configuration**
  - `application.yml`: configures `spring.data.mongodb.uri` (default `mongodb://localhost:27017/job_posting_db`) and basic logging.
  - `MongoConfig`: enables auditing via `@EnableMongoAuditing`.

### Running the application

1. Ensure MongoDB is running locally and accessible via the URI in `application.yml`.
2. Build and run:
   - `mvn spring-boot:run`
3. Example requests (using `curl` or Postman):
   - Create:
     - `POST /api/v1/job-postings`
   - Read single:
     - `GET /api/v1/job-postings/{id}`
   - List:
     - `GET /api/v1/job-postings?page=0&size=20`
   - Update (with version from last read):
     - `PUT /api/v1/job-postings/{id}`
   - Delete:
     - `DELETE /api/v1/job-postings/{id}`

