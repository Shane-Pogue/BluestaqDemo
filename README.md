Notes App (com.example.demo)

A lightweight, self-hosted note-taking web application and REST API built with Spring Boot 4.2.0, Java 25, PostgreSQL 17, and Docker Compose. Designed for single-developer maintainability while enforcing clean architectural boundaries, SOLID principles, Aspect-Oriented Programming (AOP), and automated ArchUnit verification.

Features

• Full CRUD + Optimistic Locking: Create, read, update, and delete notes with @Version concurrency checks (409 Conflict on stale tab overwrites).
• Markdown & Plain Text Rendering: Server-side CommonMark rendering (including GFM tables and task-list checkboxes) with HTML escaping and URL sanitization to prevent XSS.
• Multi-Format Text Ingestion:
• Structured JSON (POST /api/v1/notes)
• Raw text or Markdown streams (POST /api/v1/notes/raw with text/plain or text/markdown)
• File uploads (POST /api/v1/notes/import supporting .md, .markdown, .txt, .text, .log, .csv, .json with strict UTF-8 validation)
• Safe Case-Insensitive Search & Pagination: Searches across titles and content with SQL LIKE wildcard escaping (%, _, \) and bounded pagination (default: 20, max: 100).
• Built-In Security & Observability: Form login + HTTP Basic authentication, CSRF protection for browser sessions, AOP execution timing (LoggingAspect), and service failure auditing (ErrorHandlingAspect).

Quick Start


Option 1: Docker Compose (PostgreSQL 17 — Recommended)

1. Create a .env file in the project root:env
   POSTGRES_PASSWORD=strongdbpass
   APP_USERNAME=admin
   APP_PASSWORD=strongapppass
   Use code with caution.
2. Build and start the stack:bash
   docker compose up --build
   Use code with caution.
3. Open http://localhost:8080 and sign in with admin / strongapppass.

Option 2: Local Development (IntelliJ IDEA / Gradle — H2 In-Memory)

1. Run from terminal or start DemoApplication.java in IntelliJ:bash
   gradle bootRun --console=plain --stacktrace
   Use code with caution.
2. Open http://localhost:8080 and sign in with admin / changeme.

Run Automated Verification Suite

Executes ArchUnit boundary checks, AOP weaving/ordering tests, domain/XSS unit tests, and MockMvc integration tests:
bash
gradle test --console=plain --stacktrace
Use code with caution.

REST API Overview


Method	Endpoint	Content-Type	Purpose
GET
/api/v1/notes?q=&page=0&size=20	—	Paginated list & escaped keyword search
GET
/api/v1/notes/{noteId}	—	Retrieve a single note
POST
/api/v1/notes	application/json	Create note (NoteDTO.OnCreate)
POST
/api/v1/notes/raw	text/plain, text/markdown	Create note from raw text body
POST
/api/v1/notes/import	multipart/form-data	Import UTF-8 text/Markdown file
PUT
/api/v1/notes/{noteId}	application/json	Update note with version check (NoteDTO.OnUpdate)
DELETE
/api/v1/notes/{noteId}	—	Delete a note
GET
/actuator/health	—	Unauthenticated container health probe


Architectural Decisions & Engineering Rationale


1. Feature-First Packaging & Persistence Ignorance (domain/ vs. entity/)

• Decision: Organized code vertically by business capability under features/notes/ (controller, domain, dto, entity, infrastructure, service), kept Note.java completely free of JPA/Spring annotations, and isolated NoteEntity.java in its own entity/ package.
• Why: Following Domain-Driven Design (Persistence Ignorance) and the Dependency Inversion Principle (DIP), core business invariants (title/content length limits, whitespace normalization, raw-heading extraction) remain testable in plain Java without framework coupling. Placing JPA entities in a dedicated entity/ folder keeps database mappings easy to locate while preventing persistence models from leaking into controllers or services—enforced automatically via ArchUnit.

2. Single Unified NoteDTO with Validation Groups (OnCreate, OnUpdate)

• Decision: Used a single immutable Java record (NoteDTO) across all JSON CRUD endpoints instead of maintaining separate CreateNoteRequest, UpdateNoteRequest, and NoteResponse classes.
• Why: Reduces DTO proliferation and cognitive overhead for a single maintainer while preserving strict API contract guarantees via Jakarta Bean Validation groups (OnCreate ignores id/version; OnUpdate enforces @NotNull version so updates cannot bypass concurrency checks).

3. Polymorphic Strategy Dispatch for Content Rendering

• Decision: Replaced conditional format branching (if/else or switch) with FormatRenderStrategy implementations (MarkdownRenderStrategy, PlainTextRenderStrategy) injected into CommonMarkSanitizedRenderer.
• Why: Applies the Open/Closed Principle (OCP) and Strategy Pattern—supporting a new text format (such as AsciiDoc or reStructuredText) requires adding a single new @Component implementation without modifying existing rendering code.

4. Server-Side Markdown Rendering with Native HTML Escaping

• Decision: Rendered Markdown to HTML on the backend using CommonMark with .escapeHtml(true) and .sanitizeUrls(true) rather than shipping a heavy client-side JavaScript Markdown parser or extra sanitization libraries.
• Why: Keeps the frontend to a single zero-build index.html file, neutralizes DOM-based XSS vectors (<script>, onerror, javascript: URIs) at the server boundary before reaching the browser, and minimizes third-party dependency surface area.

5. Optimistic Locking (@Version) & Escaped LIKE Search

• Decision: Added @Version on NoteEntity with explicit version verification in NoteService.updateNote(), and escaped \, %, and _ characters in search queries.
• Why: Prevents silent lost updates when editing the same note across multiple browser tabs (409 Conflict), and prevents user search terms containing % or _ (e.g., 100%) from acting as unintended SQL LIKE wildcards across both H2 and PostgreSQL.

6. Dual-Mode Database Strategy (H2 Local + PostgreSQL Docker)

• Decision: Defaulted local development to in-memory H2 (application.yml) and isolated PostgreSQL 17 behind the docker Spring profile (application-docker.yml), letting Hibernate manage schema updates directly.
• Why: Enables zero-setup local startup and fast integration tests without external services, while running against real PostgreSQL with persistent Docker volumes (pgdata) in containerized deployments.

7. Hybrid Authentication & CSRF Strategy

• Decision: Enabled Spring Security with Form Login + cookie-based CSRF (CookieCsrfTokenRepository) for browser sessions, while exempting stateless Authorization: Basic requests from CSRF.
• Why: Protects interactive browser sessions against cross-site request forgery while allowing curl scripts and CLI tools to call POST/PUT/DELETE endpoints directly via -u admin:password.

8. Ordered Cross-Cutting Aspects & Self-Contained Integration Tests

• Decision: Separated cross-cutting execution timing (LoggingAspect, @Order(8)) and failure auditing (ErrorHandlingAspect, @Order(9)) using named pointcuts and the least-powerful advice types (@Around only where duration measurement spans target invocation; @AfterThrowing for exception telemetry), and attached explicit .with(user(...)) post-processors in NoteControllerTest.
• Why: Ensures deterministic aspect precedence, keeps business services free of logging/auditing boilerplate (Single Responsibility Principle), and guarantees reproducible security context propagation across standard and multipart MockMvc tests.

Project Structure

text
demo/
├── build.gradle
├── settings.gradle
├── Dockerfile
├── docker-compose.yml
└── src/
├── main/
│   ├── resources/
│   │   ├── application.yml
│   │   ├── application-docker.yml
│   │   └── static/index.html
│   └── java/com/example/demo/
│       ├── DemoApplication.java
│       ├── features/notes/
│       │   ├── controller/NoteController.java
│       │   ├── domain/{Note.java, NoteFormat.java}
│       │   ├── dto/NoteDTO.java
│       │   ├── entity/NoteEntity.java
│       │   ├── infrastructure/{CommonMarkSanitizedRenderer.java, FormatRenderStrategy.java, JpaNoteRepositoryAdapter.java, MarkdownRenderStrategy.java, PlainTextRenderStrategy.java, SpringDataNoteJpaRepository.java}
│       │   └── service/{ContentRenderer.java, NoteRepository.java, NoteService.java, NoteUseCase.java}
│       └── shared/
│           ├── aop/{ErrorAuditService.java, ErrorHandlingAspect.java, LoggingAspect.java}
│           ├── config/SecurityConfig.java
│           └── error/{GlobalExceptionHandler.java, NoteNotFoundException.java}
└── test/java/com/example/demo/
├── AspectComplianceTest.java
├── NoteControllerTest.java
├── NoteDomainAndRendererTest.java
└── ArchitectureTest.java
Use code with caution.