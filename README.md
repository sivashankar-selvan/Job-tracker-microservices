# 🚀 Job Tracker Microservices

> Production-grade microservices backend for tracking job applications — built with Spring Boot 3, Apache Kafka, Spring Cloud Gateway, Netflix Eureka, Resilience4j, JWT Authentication, and Docker Compose.

---

## 📸 Screenshots

> _Add your screenshots here after capturing them_

### Eureka Dashboard — All Services Registered
<img width="1699" height="1693" alt="image" src="https://github.com/user-attachments/assets/0880a382-189e-4b0b-b790-acd5ee34aa0c" />


### API Gateway — Register & Login
<img width="1918" height="967" alt="image" src="https://github.com/user-attachments/assets/0263ead8-f446-40f9-bb09-1a7eb3236e24" />


### Job Service — Create & Status Transition
<img width="1918" height="927" alt="image" src="https://github.com/user-attachments/assets/a460b9c2-f36b-4104-a373-7b86054b50a8" />

Kafka Trigger

<img width="1917" height="920" alt="image" src="https://github.com/user-attachments/assets/cb071f27-b5c2-4858-b409-a1792bc3f7ec" />



### Kafka Event — Email Notification
<img width="1853" height="866" alt="image" src="https://github.com/user-attachments/assets/7e7c2222-368b-4a4b-9f07-91e9a21a2f31" />


### Circuit Breaker — Fallback Response
<img width="1917" height="967" alt="image" src="https://github.com/user-attachments/assets/3b32f24d-c8f3-45a2-bf05-d0465ce595c0" />


---

## 🏗️ Architecture

```
                        CLIENT (Postman / Frontend)
                                   │
                                   ▼
                    ┌──────────────────────────────┐
                    │         API GATEWAY           │
                    │           :8080               │
                    │  • JWT Authentication         │
                    │  • Request Routing            │
                    │  • Circuit Breaker            │
                    └──────────────┬───────────────┘
                                   │
               ┌───────────────────┼───────────────────┐
               ▼                   ▼                   ▼
    ┌─────────────────┐  ┌─────────────────┐  ┌──────────────────┐
    │   USER SERVICE  │  │   JOB SERVICE   │  │   NOTIFICATION   │
    │      :8081      │  │      :8082      │  │     SERVICE      │
    │  • Register     │  │  • CRUD Jobs    │  │      :8083       │
    │  • Login        │  │  • State Machine│  │  • Kafka Consumer│
    │  • JWT Issuing  │  │  • Status Hist  │  │  • Email Sending │
    │  • MySQL        │  │  • Stats API    │  │  • Retry + DLQ   │
    └─────────────────┘  │  • PostgreSQL   │  └──────────────────┘
                         │  • Kafka Produce│            ▲
                         └────────────────┘            │
                                   │                   │
                                   │    KAFKA TOPIC    │
                                   └──► job-status  ───┘
                                        events

    ┌─────────────────────────────────────────────────┐
    │              NETFLIX EUREKA :8761               │
    │           Service Discovery & Registry          │
    └─────────────────────────────────────────────────┘
```

---

## ⚙️ Tech Stack

| Category | Technology |
|---|---|
| Backend Framework | Java 21 + Spring Boot 3.2 |
| API Gateway | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| Async Messaging | Apache Kafka |
| Fault Tolerance | Resilience4j Circuit Breaker |
| Authentication | JWT + Spring Security 6 |
| Password Hashing | BCrypt |
| ORM | Hibernate / Spring Data JPA |
| User DB | MySQL 8 |
| Job DB | PostgreSQL 16 |
| Email | JavaMailSender + Gmail SMTP |
| Containerization | Docker + Docker Compose |
| Build Tool | Maven Multi-module |

---

## 🧩 Microservices Breakdown

### 1. API Gateway (port 8080)
- Single entry point for all client requests
- JWT token validation using `GlobalFilter`
- Routes traffic to correct service via Eureka (`lb://service-name`)
- Circuit Breaker with Resilience4j — instant fallback if service is down
- Forwards authenticated user email as `X-User-Email` header

### 2. User Service (port 8081 → MySQL)
- User registration with BCrypt password hashing
- JWT token generation on login
- Stateless authentication (no session)
- Registers with Eureka on startup

### 3. Job Service (port 8082 → PostgreSQL)
- Full CRUD for job applications
- Finite State Machine enforcing strict status transitions
- Complete audit trail via `StatusHistory` entity
- Pagination + filtering by status
- Analytics dashboard (`/api/stats`)
- Kafka Producer — publishes `JobEvent` to `job-status-events` topic when status reaches INTERVIEW or beyond
- Uses `applicationId` as Kafka message key for guaranteed ordering

### 4. Notification Service (port 8083 → no DB)
- Kafka Consumer — listens to `job-status-events` topic
- Consumer Group: `notification-service-group`
- Manual offset acknowledgment — commits only after email success
- Retry mechanism — 3 retries with 2 second backoff
- Dead Letter Queue — failed messages sent to `job-status-events-DLQ`
- Sends HTML emails via Gmail SMTP

---

## 🔄 Status Flow (State Machine)

```
SAVED ──► APPLIED ──► SCREENING ──► INTERVIEW ──► OFFER ──► ACCEPTED
                          │               │           │
                          ▼               ▼           ▼
                       REJECTED       REJECTED    REJECTED
```

Any invalid transition (e.g. SAVED → OFFER) returns:
```json
{
  "status": 400,
  "message": "Cannot transition from SAVED to OFFER",
  "timestamp": "2025-04-01T10:00:00"
}
```

---

## 📨 Kafka Event Flow

```
Job reaches INTERVIEW status
         │
         ▼
Job Service publishes JobEvent:
{
  "eventType": "STATUS_CHANGED",
  "userEmail": "siva@gmail.com",
  "companyName": "Google",
  "role": "Backend Engineer",
  "newStatus": "INTERVIEW",
  "applicationId": 1,
  "occurredAt": "2025-04-01T10:00:00"
}
         │
         ▼ topic: job-status-events (3 partitions)
         │
         ▼
Notification Service consumes event
         │
    ┌────┴────┐
    ▼         ▼
 Success    Failure
    │         │
 Acknowledge  Retry (3x, 2s interval)
 Offset ✅    │
              ▼ still failing
           Send to DLQ
           job-status-events-DLQ
```

---

## ⚡ Circuit Breaker States

```
CLOSED ──────► OPEN ──────► HALF_OPEN
  ▲               │              │
  │   recovered   │   test req   │
  └───────────────┴──────────────┘

CLOSED    → Normal operation, requests flow through
OPEN      → Service down, fallback returned instantly
HALF_OPEN → Testing recovery, limited requests allowed
```

Config:
- Sliding window: 5 requests
- Failure threshold: 50%
- Wait in OPEN state: 10 seconds
- Test calls in HALF_OPEN: 3

---

## 🚀 Run Locally with Docker Compose

### Prerequisites
- Docker Desktop running
- Java 21
- Maven

### Clone and Start

```bash
git clone https://github.com/YOURUSERNAME/job-tracker-microservices.git
cd job-tracker-microservices
docker-compose up --build
```

First run takes 3-5 minutes (downloads images + builds all services).

### Verify Everything is Running

```bash
docker ps
```

Should show 9 containers:
```
zookeeper
kafka
mysql-db
postgres-db
eureka-server
user-service
job-service
notification-service
api-gateway
```

Open Eureka Dashboard:
```
http://localhost:8761
```

Should show all 4 services registered.

### Stop Everything

```bash
docker-compose down
```

---

## 🔗 API Endpoints

> All requests go through API Gateway: `http://localhost:8080`

### Authentication (no token required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/users/register` | Register new user |
| POST | `/api/users/login` | Login → returns JWT |

### Job Applications (JWT required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/jobs` | Create application |
| GET | `/api/jobs` | Get all (paginated + filtered) |
| GET | `/api/jobs/{id}` | Get single application |
| PUT | `/api/jobs/{id}` | Update details |
| PATCH | `/api/jobs/{id}/status` | Update status (validated) |
| DELETE | `/api/jobs/{id}` | Delete application |
| GET | `/api/jobs/{id}/history` | Full status history |

### Analytics

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/stats` | Application analytics |

### Query Parameters for GET /api/jobs

```
?page=0&size=10           → pagination
?status=INTERVIEW         → filter by status
?status=APPLIED&page=1    → filter + paginate
```

---

## 📬 Sample Requests

### Register
```bash
curl -X POST http://localhost:8080/api/users/register \
-H "Content-Type: application/json" \
-d '{
  "name": "Sivashankar",
  "email": "siva@gmail.com",
  "password": "pass123"
}'
```

### Login
```bash
curl -X POST http://localhost:8080/api/users/login \
-H "Content-Type: application/json" \
-d '{
  "email": "siva@gmail.com",
  "password": "pass123"
}'
```

### Create Job
```bash
curl -X POST http://localhost:8080/api/jobs \
-H "Content-Type: application/json" \
-H "Authorization: Bearer YOUR_TOKEN" \
-d '{
  "companyName": "Google",
  "role": "Backend Engineer",
  "appliedDate": "2025-04-01",
  "notes": "Referred by senior"
}'
```

### Update Status
```bash
curl -X PATCH http://localhost:8080/api/jobs/1/status \
-H "Content-Type: application/json" \
-H "Authorization: Bearer YOUR_TOKEN" \
-d '{
  "newStatus": "APPLIED",
  "note": "Applied via portal"
}'
```

### Get Stats
```bash
curl -X GET http://localhost:8080/api/stats \
-H "Authorization: Bearer YOUR_TOKEN"
```

**Response:**
```json
{
  "totalApplications": 5,
  "byStatus": {
    "SAVED": 1,
    "APPLIED": 1,
    "SCREENING": 0,
    "INTERVIEW": 2,
    "OFFER": 1,
    "ACCEPTED": 0,
    "REJECTED": 0
  },
  "interviewRate": "60.0%",
  "offerRate": "20.0%",
  "mostAppliedRole": "Backend Engineer",
  "thisWeekApplications": 3
}
```

---

## 🗄️ Database Schema

### MySQL — userservice_db

```sql
users
├── id          BIGINT (PK, auto)
├── name        VARCHAR (not null)
├── email       VARCHAR (unique, not null)
├── password    VARCHAR (bcrypt hashed)
└── created_at  DATETIME
```

### PostgreSQL — jobservice_db

```sql
job_applications
├── id            BIGINT (PK, auto)
├── user_email    VARCHAR (not null)
├── company_name  VARCHAR (not null)
├── role          VARCHAR (not null)
├── status        VARCHAR (enum)
├── applied_date  DATE
├── notes         TEXT
├── reminder_date DATE
├── created_at    TIMESTAMP
└── last_updated  TIMESTAMP

status_history
├── id              BIGINT (PK, auto)
├── application_id  BIGINT (FK)
├── old_status      VARCHAR
├── new_status      VARCHAR
├── changed_at      TIMESTAMP
└── note            TEXT
```

---

## 🏗️ Project Structure

```
job-tracker-microservices/
├── docker-compose.yml
├── pom.xml                    ← parent POM
├── eureka-server/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── api-gateway/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       └── main/java/com/jobtracker/gateway/
│           ├── config/
│           │   ├── GatewayConfig.java
│           │   └── SecurityConfig.java
│           ├── security/
│           │   ├── JwtUtil.java
│           │   └── JwtAuthenticationFilter.java
│           └── controller/
│               └── FallbackController.java
├── user-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       └── main/java/com/jobtracker/userservice/
│           ├── controller/AuthController.java
│           ├── service/AuthService.java
│           ├── repository/UserRepository.java
│           ├── model/User.java
│           ├── dto/
│           ├── security/
│           └── exception/
├── job-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       └── main/java/com/jobtracker/jobservice/
│           ├── controller/JobApplicationController.java
│           ├── service/JobApplicationService.java
│           ├── repository/
│           ├── model/
│           ├── dto/
│           ├── events/
│           │   ├── JobEvent.java
│           │   └── JobEventPublisher.java
│           ├── config/KafkaProducerConfig.java
│           ├── enums/ApplicationStatus.java
│           └── exception/
└── notification-service/
    ├── Dockerfile
    ├── pom.xml
    └── src/
        └── main/java/com/jobtracker/notificationservice/
            ├── consumer/JobEventConsumer.java
            ├── service/EmailService.java
            ├── events/JobEvent.java
            └── config/KafkaConsumerConfig.java
```

---

## 🔑 Key Design Patterns Used

| Pattern | Where Used |
|---|---|
| Database per Service | MySQL (users) + PostgreSQL (jobs) |
| Event Driven Architecture | Kafka async communication |
| Circuit Breaker | Resilience4j on Gateway |
| Dead Letter Queue | Failed Kafka messages |
| Finite State Machine | Job status transitions |
| API Gateway Pattern | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| DTO Pattern | All request/response objects |
| Stateless Authentication | JWT tokens |
| Audit Trail | StatusHistory entity |

---

## 👨‍💻 Author

**Sivashankar S**
- GitHub: [@sivashankar](https://github.com/sivashankar)
- LinkedIn: [Sivashankar S](https://linkedin.com/in/sivashankar)
- Email: sivashankarselvan@gmail.com
