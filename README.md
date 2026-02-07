# AURUM Full Stack Portfolio Management

Comprehensive platform for precision portfolio intelligence, risk analytics, agent advisory, and research lab.

---

## Tech Stack

- **Frontend**: React 18 (TypeScript), Vite, TailwindCSS, Zustand, Recharts, Axios
- **Backend**: Spring Boot 3 (Java 17), RESTful API, Spring Data JPA (MySQL/H2), Lombok, Spring Shell, OpenAPI/Swagger, Yahoo Finance API

---

## Project Structure

```
Aurum/
├── backend/        # Spring Boot API server
│   ├── src/main/java/com/example/
│   │   ├── BeApplication.java
│   │   ├── api/ (controllers, DTOs, exceptions)
│   │   ├── application/ (services)
│   │   ├── config/
│   │   ├── domain/
│   │   └── repository/
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── schema.sql
│   └── pom.xml
├── frontend/       # React app
│   ├── src/
│   │   ├── api/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── store/
│   │   ├── types/
│   │   ├── utils/
│   │   ├── hooks/
│   │   └── styles/
│   ├── index.html
│   └── package.json
└── README.md       # This file
```

---

## Features

### Core Features
- **Multi-mode operation**: LIVE, SIMULATION, RESEARCH
- **Terminal mode**: Command execution, shortcuts, UI parity
- **Portfolio Overview**: Real-time tracking, allocation, performance, asset-level stats
- **Risk Decomposition**: AI-driven risk analysis, volatility, beta, VaR, stress tests, risk limits
- **Agent Advisory Panel**: AI-powered risk, alpha, behavioral, contrarian agents, actionable recommendations
- **Behavioral Analytics**: Pattern detection, metrics, agent reliability, bias heatmap, timing insights
- **Decision Journal**: Log, review, and attribute trading decisions, contract outcomes
- **Research Lab**: Hypothesis library, backtests, Monte Carlo stress tests, paper trading, promotion checklist
- **Market News & Reports**: Live headlines, symbol-specific news, analyst reports, MarketAux integration
- **Explore**: Famous companies, live market data, compare list, watchlist, buy/sell integration
- **Configuration**: User preferences, auto-refresh, notifications, sidebar, shortcuts

### UI Components
- **Charts**: Allocation, risk, performance, equity curve, radar, bar charts
- **Panels**: Intelligence, agent debates, reports, modals, detail views
- **Modals**: Chart details, news details, report details
- **Sidebar & TopBar**: Navigation, quick access

### Backend Integration
- **Spring Boot API**: Portfolio, risk, agent, behavior, journal, research, news, config, terminal endpoints
- **Swagger/OpenAPI**: API docs at `/swagger-ui.html`
- **MySQL/H2**: Data persistence
- **Terminal commands**: Parity with backend shell

### Security & Production
- Exception handling, validation, logging
- ACID transactions, indexed queries
- Layered architecture (Controller → Service → Domain → Repository)

---

## Backend API Endpoints

- **Portfolio Management**: Create, view, buy/sell/remove positions, performance metrics
- **Risk Decomposition**: Portfolio risk summary, asset-level risk, stress tests, risk limits
- **Agent Advisory**: AI agent assessments, signals, arbitration, reliability
- **Behavioral Analytics**: Patterns, metrics, agent disagreements, summary
- **Decision Journal**: Log, review, and attribute trading decisions
- **Research Lab**: Hypothesis library, backtests, paper trading, promotion checklist
- **Market News & Reports**: Latest news, symbol-specific, analyst reports, live feeds
- **Configuration**: System, agent, data source, user preferences
- **Terminal Mode**: Command execution, shortcuts, UI parity

### API Documentation
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI Spec: http://localhost:8080/v3/api-docs

### Database
- Default: MySQL (localhost:3306, DB: aurum_db, user: root, password: password)
- Test: H2 in-memory

---

## Getting Started

### Backend
```bash
cd backend
./mvnw spring-boot:run
```

### Frontend
```bash
cd frontend
npm install
npm run dev
```

---

## License

MIT
