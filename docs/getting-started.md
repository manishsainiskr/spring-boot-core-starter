# Getting Started

## Prerequisites
- Java 21 LTS
- Maven Wrapper (`./mvnw` / `.\mvnw.cmd`)
- MongoDB 7+ (local or container)
- Node.js 20+ (only for `scripts/setup.mjs` and code generators)

## Local Run
```bash
cp .env.example .env
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```
Health check: `GET http://localhost:8080/api/v1/health`
