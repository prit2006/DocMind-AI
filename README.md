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
