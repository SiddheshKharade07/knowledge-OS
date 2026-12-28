<div align="center">

# KnowledgeOS

### An evidence-grounded AI knowledge assistant for organizational documents.

**Turn scattered company documents into searchable, permission-aware knowledge — with answers backed by relevant sources.**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.9-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.1.2-6DB33F)](https://docs.spring.io/spring-ai/reference/)
[![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.5-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-pgvector-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

[Repository](https://github.com/SiddheshKharade07/knowledge-OS) · [Report an issue](https://github.com/SiddheshKharade07/knowledge-OS/issues)

</div>

---

## Overview

KnowledgeOS is an enterprise-oriented document knowledge assistant built around **Retrieval-Augmented Generation (RAG)**. It lets teams upload organizational documents, organize access by department, and ask questions in natural language.

Instead of relying only on an LLM's pre-trained knowledge, KnowledgeOS retrieves relevant passages from the organization's own document collection and uses that evidence to generate responses. Answers can include source citations, while the retrieval pipeline exposes structured debug information to help inspect how relevant context was selected.

The project combines a Spring Boot backend, a React application, PostgreSQL with pgvector, and S3-compatible object storage through MinIO.

## Why KnowledgeOS?

Organizational knowledge is often spread across handbooks, policies, technical guides, and internal FAQs. Finding the right information takes time, and a generic AI response is not necessarily grounded in the documents a team trusts.

KnowledgeOS is designed to address that gap:

- **Ask questions, not search keywords.** Query documents using natural language.
- **Ground responses in retrieved evidence.** Retrieve relevant document chunks before generating knowledge-based answers.
- **Respect organizational boundaries.** Associate documents with departments and apply user/department-aware retrieval.
- **Inspect retrieval decisions.** Review lexical, semantic, fused, and reranked candidates through RAG debug information.
- **Keep conversations flowing.** Stream generated responses and citations to the frontend.

## Key Features

### Document knowledge base
- Upload individual documents or batches of documents.
- Supports `.pdf`, `.md`, and `.txt` uploads in the frontend workflow.
- Organize documents with department associations.
- Track ingestion lifecycle states: `UPLOADED`, `PROCESSING`, `COMPLETED`, and `FAILED`.
- Inspect document content and generated chunks.
- Store uploaded files in MinIO object storage.

### Hybrid RAG retrieval
KnowledgeOS combines complementary retrieval strategies rather than depending on vector similarity alone:

1. **Query analysis** extracts useful search terms.
2. **Lexical retrieval** finds term-based matches using PostgreSQL full-text search.
3. **Semantic retrieval** finds meaning-based matches using embeddings and pgvector.
4. **Parallel execution** runs lexical and semantic retrieval concurrently using Java virtual threads.
5. **Reciprocal Rank Fusion (RRF)** combines candidate rankings.
6. **Reranking** refines the fused results to select the most relevant context.
7. **Grounded generation** uses the selected document context to prepare an answer and its citations.

The retrieval configuration exposes controls for candidate counts, similarity threshold, RRF constant, and reranking.

### Context-aware AI chat
- Stream assistant responses to the browser.
- Maintain chat sessions and conversation history.
- Classify requests into general conversation, knowledge queries, and mixed queries.
- Use conversation context to resolve follow-up questions before retrieval.
- Return document citations separately from streamed answer content.
- Handle generation and streaming failures with user-facing error states.

### Access control and administration
- JWT-based stateless authentication.
- Role-based user management with `ADMIN`, `KNOWLEDGE_MANAGER`, and `USER` roles.
- Department-aware document management and retrieval.
- Protected application routes and permission-aware frontend controls.
- User onboarding and password setup/reset flows.

### Operational visibility
- Structured RAG debug information includes analyzed search terms and candidate sets from each retrieval stage.
- Document ingestion status makes processing failures visible.
- Dedicated chat-stream executor separates long-running streams from regular request handling.

## RAG Architecture

```mermaid
flowchart TD
    A[User question] --> B[Query intent classification]
    B -->|General conversation| C[LLM response]
    B -->|Knowledge / mixed query| D[Query analysis]
    D --> E[Lexical search]
    D --> F[Semantic search]
    E --> G[Reciprocal Rank Fusion]
    F --> G
    G --> H[Reranking]
    H --> I[Top relevant document chunks]
    I --> J[Context building]
    J --> K[LLM answer generation]
    K --> L[Streamed response + citations]
```

### Document ingestion

```mermaid
flowchart TD
    A[Upload PDF / Markdown / Text] --> B[MinIO object storage]
    B --> C[Document ingestion]
    C --> D[Text extraction]
    D --> E[Token-based chunking]
    E --> F[Embedding generation]
    F --> G[(PostgreSQL + pgvector)]
    G --> H[Available for hybrid retrieval]
```

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.5.9, Spring MVC, Spring WebFlux |
| AI integration | Spring AI 1.1.2, OpenRouter-compatible OpenAI API |
| Chat model | `nvidia/nemotron-3.5-lightning:free` (configured default) |
| Embedding model | `nvidia/nemotron-3-embed-1b:free` (configured default) |
| Retrieval | PostgreSQL Full-Text Search, pgvector, cosine similarity, RRF, reranking |
| Persistence | Spring Data JPA, PostgreSQL |
| Object storage | MinIO |
| Security | Spring Security, JWT, BCrypt |
| Frontend | React 18, TypeScript, Vite, Tailwind CSS |
| Frontend data/state | TanStack Query, Zustand, Axios |
| Build tools | Maven Wrapper, npm |
| Local infrastructure | Docker Compose |

## Architecture at a Glance

```text
knowledge-OS/
├── src/
│   ├── main/
│   │   ├── java/com/example/KnowledgeOS/
│   │   │   ├── config/          # AI, storage, async and RAG configuration
│   │   │   ├── controller/     # REST and chat endpoints
│   │   │   ├── dto/            # API request/response models
│   │   │   ├── entity/         # Users, departments, documents, chunks and chats
│   │   │   ├── repository/     # Persistence and retrieval queries
│   │   │   ├── security/       # JWT authentication and authorization
│   │   │   ├── service/        # Ingestion, retrieval, RAG and business logic
│   │   │   └── util/
│   │   └── resources/
│   │       └── application.yaml
│   └── test/                   # Backend tests
├── frontend/
│   └── src/
│       ├── api/                # Typed API clients
│       ├── components/         # Shared UI, layout and auth components
│       ├── lib/                # Permissions, validation and utilities
│       ├── pages/              # Chat, documents, users and departments
│       └── stores/             # Client-side auth state
├── docker-compose.yaml         # PostgreSQL/pgvector and MinIO
├── pom.xml
└── README.md
```

## Getting Started

### Prerequisites

Install the following before running the project:

- **Java 21** or later
- **Node.js 18+** and npm
- **Docker Desktop** with Docker Compose
- An **OpenRouter API key** for the configured chat and embedding models
- Gmail SMTP credentials if you want to use email-based account setup and password reset

### 1. Clone the repository

```bash
git clone https://github.com/SiddheshKharade07/knowledge-OS.git
cd knowledge-OS
```

### 2. Start infrastructure services

The Compose file starts PostgreSQL with pgvector and MinIO.

```bash
docker compose up -d
```

Default local service endpoints:

| Service | URL / Port |
|---|---|
| PostgreSQL | `localhost:5434` |
| MinIO API | `http://localhost:9002` |
| MinIO Console | `http://localhost:9003` |

The current local Compose configuration initializes the database as `knowledgeos`. For local development, the Compose file defines development credentials; replace them with secure values before using any shared or production environment.

### 3. Configure backend environment variables

The backend reads its AI, database, storage, and mail configuration from environment variables. Set them in your terminal before starting Spring Boot.

**PowerShell:**

```powershell
$env:OPENROUTER_API_KEY="your-openrouter-api-key"

# Optional: database overrides (defaults match docker-compose.yaml)
$env:DB_URL="jdbc:postgresql://localhost:5434/knowledgeos"
$env:DB_USERNAME="knowledgeos"
$env:DB_PASSWORD="knowledgeos"

# Optional: MinIO overrides (defaults match docker-compose.yaml)
$env:MINIO_URL="http://localhost:9002"
$env:MINIO_ACCESS_KEY="your-minio-access-key"
$env:MINIO_SECRET_KEY="your-minio-secret-key"
$env:MINIO_BUCKET="knowledgeos-documents"

# Required for email-based account flows
$env:GMAIL_USERNAME="your-email@gmail.com"
$env:GMAIL_APP_PASSWORD="your-gmail-app-password"

# Optional: frontend URL used in account-related links
$env:KNOWLEDGEOS_FRONTEND_URL="http://localhost:5173"
```

Use a Gmail App Password where applicable; do not use your normal Gmail account password.

> **Security note:** Never commit API keys, SMTP credentials, JWT signing secrets, or production database/storage credentials. The current repository configuration should be reviewed and its JWT signing key externalized/rotated before deployment. Use strong, unique secrets supplied through environment variables or a secrets manager.

### 4. Run the backend

From the repository root:

**Windows (PowerShell):**
```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**
```bash
./mvnw spring-boot:run
```

The backend uses Spring Boot's default port: `8080`.

To run the test suite:

```bash
./mvnw test
```

On Windows, use `.\mvnw.cmd test`.

### 5. Run the frontend

Open another terminal:

```bash
cd frontend
npm install
```

Create a local environment file from the example:

**PowerShell:**
```powershell
Copy-Item .env.example .env.development.local
```

Keep `VITE_ENABLE_MOCKS=false` to use the real backend API. Then start Vite:

```bash
npm run dev
```

Open **http://localhost:5173**.

The Vite development server proxies `/api` requests to `http://localhost:8080`.

### Frontend scripts

Run these commands from the `frontend/` directory:

| Command | Description |
|---|---|
| `npm run dev` | Start the Vite development server |
| `npm run build` | Type-check and create a production build |
| `npm run lint` | Run ESLint |
| `npm run preview` | Preview the production build |

## Configuration Reference

| Variable | Purpose | Default |
|---|---|---|
| `OPENROUTER_API_KEY` | API key for the configured AI provider | Required |
| `DB_URL` | PostgreSQL JDBC connection URL | `jdbc:postgresql://localhost:5434/knowledgeos` |
| `DB_USERNAME` | Database username | `knowledgeos` |
| `DB_PASSWORD` | Database password | `knowledgeos` |
| `MINIO_URL` | MinIO endpoint | `http://localhost:9002` |
| `MINIO_ACCESS_KEY` | MinIO access key | `minioadmin` in local Compose |
| `MINIO_SECRET_KEY` | MinIO secret key | `minioadmin123` in local Compose |
| `MINIO_BUCKET` | Bucket used for document files | `knowledgeos-documents` |
| `GMAIL_USERNAME` | SMTP sender account | Required for email flows |
| `GMAIL_APP_PASSWORD` | SMTP app password | Required for email flows |
| `KNOWLEDGEOS_FRONTEND_URL` | Frontend URL used in generated links | `http://localhost:5173` |
| `VITE_API_BASE_URL` | Frontend API base path | `/api` |
| `VITE_ENABLE_MOCKS` | Enable the frontend demo mock layer | `false` |

## RAG Configuration

The retrieval pipeline can be tuned under `knowledgeos.rag` in `src/main/resources/application.yaml`.

| Setting | Configured default | Purpose |
|---|---:|---|
| `lexical.top-k` | `20` | Lexical candidates to retrieve |
| `semantic.top-k` | `20` | Semantic candidates to retrieve |
| `semantic.similarity-threshold` | `0.25` | Minimum semantic similarity |
| `fusion.top-k` | `20` | Candidate count after fusion |
| `fusion.rrf-k` | `60.0` | Reciprocal Rank Fusion constant |
| `reranker.top-k` | `5` | Final reranked context size |
| `reranker.enabled` | `true` | Enable/disable reranking |
| `final-context.top-k` | `5` | Final context size setting |

The exact retrieval quality and latency depend on the selected models, corpus, document quality, and configuration.

## Testing

The repository includes backend tests covering areas such as:

- Chat streaming behavior and stream error mapping
- Query intent classification
- Password reset service behavior
- Password request validation
- Password controller validation

Run all backend tests with:

```bash
./mvnw test
```

Frontend quality checks:

```bash
cd frontend
npm run lint
npm run build
```

## Current Scope

KnowledgeOS is an actively developed project. The repository currently contains the core document ingestion, hybrid retrieval, grounded chat, authentication, department/user management, and frontend workflows described above.

Some operational choices — including AI provider availability, email delivery, model rate limits, and deployment-specific secrets — depend on external configuration. Review the configuration and security settings before deploying beyond a local development environment.

## Future Improvements

Potential areas for continued development include:

- Automated evaluation of retrieval relevance and answer faithfulness
- Expanded observability for ingestion and end-to-end RAG latency
- Production deployment configuration and managed secrets
- More comprehensive integration and end-to-end test coverage
- Additional document formats and ingestion pipelines

## Author

**Siddhesh Kharade**

- GitHub: [@SiddheshKharade07](https://github.com/SiddheshKharade07)
- LinkedIn: [Siddhesh Kharade](https://linkedin.com/in/siddhesh-kharade-44b003299)

## License

This project is licensed under the [MIT License](LICENSE).
