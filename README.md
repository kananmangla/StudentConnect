# StudentConnect – Intelligent Student Support & Triage Platform

StudentConnect is a full-stack university student-support platform built with **Spring Boot (Java 21)**, **Spring AI**, **React**, and **MySQL**. Students submit their issues in plain language; the AI triage service analyzes the concern, detects single or multi-department needs, assigns priority, summarizes the request, and routes it to the appropriate university support team.

## Features
- **AI-Powered Triage & Multi-Need Detection**: Integrates Spring AI (Ollama / OpenAI compatible) with an automatic keyword-and-NLP fallback engine so triage works seamlessly even without a running LLM daemon.
- **Role-Based Access Control (JWT)**:
  - **Student**: Register, login, submit requests, track status & history, receive notifications, reply to staff notes, and submit feedback upon resolution.
  - **Staff**: View departmental cases, claim/assign cases, review AI recommendations (especially sensitive wellbeing cases), add notes, update status, and resolve cases.
  - **Admin**: Manage users & departments, monitor all cases, oversee overdue escalations, and view real-time analytics.
- **Smart Escalation Scheduler**: Background job flags cases that exceed department SLA deadlines.
- **Preloaded Realistic Demo Data**: Comes ready with 5 departments, sample students, departmental staff, admin user, and realistic active/resolved support cases.

## Quick Start (Docker Compose)
```bash
docker-compose up --build
```
- Frontend: http://localhost:3000
- Backend API: http://localhost:8080
- MySQL: `localhost:3306` (`studentconnect` / `root` / `rootpassword`)

## Demo Credentials (Password for all: `password123`)
- Student: `aarav.sharma@university.edu`, `priya.patel@university.edu`
- Staff: `finance.staff@university.edu`, `academic.staff@university.edu`, `wellbeing.staff@university.edu`, `career.staff@university.edu`, `general.staff@university.edu`
- Admin: `admin@university.edu`
