# DocMind AI

DocMind AI is a full-stack Retrieval-Augmented Generation (RAG) document intelligence application. Upload documents, search across them semantically, and chat with an AI assistant backed by your own files with persistent conversation memory and user-level document isolation.

Repository: [https://github.com/prit2006/DocMind-AI](https://github.com/prit2006/DocMind-AI)

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.1.0, Spring AI 2.0.0 (Google GenAI), Spring Security (JWT), Spring Data JPA
- **Database:** PostgreSQL 16 with `pgvector`
- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS, Zustand, React Router

## Prerequisites

- Java 21+
- Docker & Docker Compose
- Node.js 18+ and npm
- Google GenAI API key

## Getting Started

### 1. Start the Database

```bash
docker compose up -d
```

This starts PostgreSQL with `pgvector` on port `5434` (`docmind` database).

### 2. Configure Environment Variables

Copy `.env.example` to `.env` (or set the environment variables in your shell) and provide your Google GenAI API key and JWT secret.

### 3. Run the Backend

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

### 4. Run the Frontend

```bash
cd frontend/docmind-frontend
npm install
npm run dev
```

## AI Exam Preparation Module

DocMind AI includes a full-stack **Exam Preparation Suite** (`/exam-prep`) and **Admin Exam Activity Management** (`/admin/exam-activity`):

### Student Features (`/exam-prep`)
- **AI Exam Prep**: Document-grounded study guides by subject, chapter, and difficulty with source references.
- **Important Questions Generator**: 2, 4, 7, and 10-mark short/long-answer questions in simple English.
- **Quick Revision & Last-Minute Revision**: Chapter/topic-wise notes with key takeaways, formulas, and checklists.
- **AI Quiz Generator**: 4-option MCQs with one-question-at-a-time UI, explanations, and score tracking.
- **Mock Test Engine**: Timed exam-style tests (MCQs + descriptive) with countdown timer, mark-for-review, and auto-submit on timeout.
- **Flashcard Maker**: Flip-card UI with Know / Don't Know revision tracking.
- **Answer Evaluator**: Evaluates written answers against document context with AI-based estimated marks and improvement suggestions.
- **Study Planner**: Exam date, daily study targets, and chapter/topic task checklists.
- **Weak Topic Detector**: Tracks topic accuracy across quizzes and mock tests (<60% weak vs. ≥60% strong).
- **My Activity**: Personal activity history and performance summary.

### Admin Features (`/admin/exam-activity`)
- **Exam Activity Management**: Overview statistics, searchable student activity table, individual student detail modal, and subject/topic analytics.

## Project Code Visualizer

DocMind AI includes a full-stack **Project Code Visualizer** (`/project-visualizer`) and **Admin Project Analytics** (`/admin/project-analytics`) module that analyzes entire software projects using **static AST analysis** (zero Gemini dependency for graph generation) and renders interactive function/method call graphs.

### Key Capabilities
- **Project Upload & GitHub Import**:
  - Upload a `.zip` archive (up to 50 MB) or paste any public **GitHub repository URL** (`https://github.com/<owner>/<repo>`) to automatically download and extract the `main` or `master` branch.
  - Secure extraction in `ProjectStorageService` prevents **Zip Slip** path traversal, **ZIP bombs** (150 MB uncompressed / 5,000 source-file cap), and automatically ignores `node_modules`, `target`, `build`, `dist`, `.git`, `.idea`, and binary/dependency files.
- **Modular Static Code Analysis Engine**:
  - **Java (`JavaLanguageAnalyzer`)**: Powered by **JavaParser + JavaSymbolSolver**; extracts classes, interfaces, constructors, methods, line numbers, component types (`CONTROLLER`, `SERVICE`, `REPOSITORY`, `UTILITY`, `OTHER`), overloaded methods, circular calls, and cross-file method invocations.
  - **TypeScript & JavaScript (`TsJsLanguageAnalyzer`)**: Extracts functions, arrow functions, class methods, imports, and function/method invocations across `.ts`, `.tsx`, `.js`, and `.jsx` files.
- **Interactive Directed Call Graph UI (`/project-visualizer`)**:
  - Built with **React Flow (`@xyflow/react`)** and **Dagre (`@dagrejs/dagre`)** auto-layout.
  - Color-coded nodes by architectural layer (Controller, Service, Repository, Utility, Function) with incoming/outgoing call counts.
  - Supports zoom, pan, drag, fit-to-screen, search by function/class name, filtering by language/class/file, **Isolate Connected** mode, and a side panel displaying callers, callees, and source snippets.
- **Optional Token-Optimized Gemini AI Explanations**:
  - Triggered only on demand via **Explain with AI** in the function details panel (`FUNCTION`, `CLASS`, `FLOW`, `ARCHITECTURE` modes).
  - Sends only the selected function's minimal snippet and immediate caller/callee context, caches explanations in PostgreSQL, logs token usage in `GeminiUsageLog`, and degrades gracefully if Gemini is unavailable.
- **User Isolation & Admin Analytics (`/admin/project-analytics`)**:
  - Every user's projects, analyses, and graphs are strictly isolated by `user_id`.
  - Admins can view global metrics (registered users, uploaded/analyzed projects, detected functions, call relationships, analysis failures, Gemini requests/tokens), search users, inspect per-user project history, and open any user's call graph in **read-only mode**.

### Database Entities
- `CodeProject`, `ProjectAnalysis`, `CodeFunction`, `FunctionCall`, `ProjectAnalysisActivity`, `GeminiUsageLog`

### REST API Endpoints
- **User APIs (`/api/v1/projects`)**: `POST /upload`, `POST /import-github`, `GET /`, `GET /{projectId}`, `DELETE /{projectId}`, `POST /{projectId}/analyze`, `GET /{projectId}/analysis`, `GET /{projectId}/graph`, `GET /{projectId}/functions`, `GET /{projectId}/functions/{functionId}`, `POST /{projectId}/functions/{functionId}/explain`
- **Admin APIs (`/api/v1/admin/project-analytics`)**: `GET /overview`, `GET /users`, `GET /users/{userId}`, `GET /projects`, `GET /projects/{projectId}/graph`, `GET /activity`

## Project Structure

```
DocMind AI/
├── src/main/java/com/substring/docmind/   # Spring Boot backend (controllers, services, entities, security)
├── src/main/resources/                    # Application configuration
├── frontend/docmind-frontend/             # React + TypeScript + Vite frontend
├── docs/                                  # Architecture and design notes
├── docker-compose.yml                     # PostgreSQL + pgvector service
├── init.sql                               # Database initialization script
└── pom.xml                                # Maven configuration
```
