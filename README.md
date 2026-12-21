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
