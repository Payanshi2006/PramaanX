# PramaanX — AICTE SmartVerify

Monorepo for **AICTE SmartVerify**, a verification platform built with a Spring Boot REST API backend and a React.js frontend.

## Tech Stack

- **Backend:** Java, Spring Boot, Spring Web, Spring Data JPA, Spring Security, JWT
- **Database:** MySQL 8+
- **Frontend:** React.js (JavaScript)

## Folder Guide

> Note: Subprojects are being scaffolded incrementally.

```text
PramaanX/
├── backend/       # Spring Boot application (REST API, security, JPA, MySQL 8+)
├── frontend/      # React.js (JavaScript) web client
├── uploads/       # Local file storage directory (ignored by Git)
├── .gitignore     # Git ignore rules for build outputs, secrets, uploads, and IDE files
└── README.md      # Project overview and repository guide
```

## Prerequisites

- **Java** (JDK 17+ recommended) & **Maven** (or included Maven wrapper once scaffolded)
- **MySQL 8+**
- **Node.js** & **npm**

## Notes

- Keep secrets, database credentials, and JWT keys in environment variables or local `.env` files (never commit `.env`).
- Local build artifacts (`target/`, `node_modules/`), uploaded files (`uploads/`), and IDE configuration (`.idea/`) are excluded via `.gitignore`.
