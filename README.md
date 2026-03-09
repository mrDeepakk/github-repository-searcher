# GitHub Repository Searcher

A production-quality Spring Boot REST API that searches GitHub repositories using the GitHub REST API and persists results in a PostgreSQL database.

---

## Setup Instructions

### Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 13+ or Any Online PostgreSQL Database URI

### 1. Clone Repository 

```bash
git clone https://github.com/mrDeepakk/github-repository-searcher.git
cd github-repository-searcher
```

### 2. Configure `application.properties`

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://aws-1-ap-southeast-1.pooler.supabase.com:5432/postgres?sslmode=require
spring.datasource.username=postgres.username
spring.datasource.password=YOUR_PASSWORD

# GitHub API Token
github.api.token=ghp_YOUR_PERSONAL_ACCESS_TOKEN
```

Get a GitHub token at: https://github.com/settings/tokens (Classic → `public_repo` scope is enough)

### 3. Build & Run

```bash
# Build
.\mvnw clean package -DskipTests

# Run
.\mvnw spring-boot:run
```

The application starts on **http://localhost:8080**

### 4. Swagger UI

Open: **http://localhost:8080/swagger-ui/index.html**
