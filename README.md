<div align="center">
  <h1>🚀 Zaphire Job Portal System</h1>
  <p>A comprehensive, Microservices-based Applicant Tracking System (ATS) and Job Portal built with Spring Boot, React, MySQL, and RabbitMQ.</p>
</div>

---

## 📖 Overview

**Zaphire** is a robust, enterprise-grade application designed to streamline the recruitment process. It provides an end-to-end platform for both **Recruiters** (to post jobs, manage applications, and screen candidates) and **Candidates** (to browse open roles, apply with their resumes, and track their application status). 

The entire backend is built using a modern **Microservices Architecture** to ensure high availability, scalability, and loose coupling, with asynchronous event-driven communication powered by RabbitMQ.

---

## 🛠️ Technology Stack

* **Backend:** Java 17, Spring Boot 3.2, Spring Cloud (Gateway, Eureka, Config), Hibernate/JPA
* **Frontend:** React.js (Served via Nginx)
* **Database:** MySQL 8.0 (Multiple schemas for microservices)
* **Messaging:** RabbitMQ (Asynchronous Event-Driven Architecture)
* **Storage:** AWS S3 (For resume/document storage)
* **Containerization:** Docker & Docker Compose
* **API Documentation:** SpringDoc / Swagger UI

---

## 🏗️ Architecture Design

Zaphire utilizes a standard API Gateway pattern with a central Service Registry and decentralized databases per microservice.

```mermaid
graph TD
    UI[React Frontend] --> APIGW[API Gateway]
    
    subgraph Core Business Services
        APIGW --> US[User Service]
        APIGW --> JS[Job Service]
        APIGW --> AS[Application Service]
        APIGW --> SS[Screening Service]
    end
    
    subgraph Infrastructure Services
        CS[Config Server]
        ES[Eureka Server]
    end
    
    subgraph Databases & Messaging
        US --> DB1[(MySQL: users_db)]
        JS --> DB2[(MySQL: jobs_db)]
        AS --> DB3[(MySQL: applications_db)]
        SS --> DB4[(MySQL: screening_db)]
        
        US -.-> RMQ[RabbitMQ Message Broker]
        AS -.-> RMQ
        SS -.-> RMQ
        RMQ --> NS[Notification Service]
        
        AS --> S3[AWS S3 Storage]
    end

    ES -.-> |Service Discovery| APIGW
    ES -.-> |Service Discovery| US
    ES -.-> |Service Discovery| JS
    ES -.-> |Service Discovery| AS
    ES -.-> |Service Discovery| SS
    ES -.-> |Service Discovery| NS
```

---

## 📦 Microservices Breakdown

The project consists of exactly **11 Docker containers**: 8 Spring Boot applications, a React frontend, and 2 infrastructure backing services.

### Core Business Services
1. **`user-service` (Port 8081)**: Manages authentication, user registration, JWT token generation, and maintains profiles/roles for Candidates and Recruiters.
2. **`job-service` (Port 8082)**: Handles the creation, reading, updating, and deletion (CRUD) of job postings. Includes robust search and filtering capabilities.
3. **`application-service` (Port 8083)**: Manages candidate job applications. It securely processes and uploads candidate resumes to AWS S3 and tracks the lifecycle of an application.
4. **`screening-service` (Port 8084)**: Evaluates submitted applications against specific job requirements. It scores, ranks, and shortlists top candidates for recruiters.
5. **`notification-service` (Port 8085)**: A purely event-driven service that listens to RabbitMQ queues to dispatch asynchronous email notifications via Gmail SMTP (e.g., application confirmation, screening updates).

### Infrastructure Services
6. **`api-gateway` (Port 8080)**: The single entry point into the backend cluster. Routes all incoming HTTP requests from the frontend to the appropriate microservice.
7. **`eureka-server` (Port 8761)**: Service registry. All microservices register themselves here so the API Gateway can dynamically discover and route traffic to them.
8. **`config-server` (Port 8888)**: Centralized configuration management. Serves configuration properties to all Spring Boot microservices upon startup.

### Backing Services & Frontend
9. **`mysql` (Port 3306)**: Relational database hosting isolated databases (`users_db`, `jobs_db`, `applications_db`, `screening_db`).
10. **`rabbitmq` (Port 5672/15672)**: Message broker used for decoupling services.
11. **`zaphire-frontend` (Port 3000)**: React-based user interface.

---

## 🔄 Core Business Flow

1. **Onboarding:** A Candidate or Recruiter registers via the `user-service`. The service generates an event, and the `notification-service` sends a welcome email.
2. **Job Publishing:** A Recruiter publishes a new open role using the `job-service`.
3. **Application Submission:** A Candidate browses active jobs and submits an application (uploading a PDF/Docx resume) via the `application-service`. The resume is uploaded to AWS S3.
4. **Screening & Ranking:** The `screening-service` is triggered to process the application. It evaluates the candidate's skills, assigns a rank, and updates the application status.
5. **Continuous Notifications:** Throughout this lifecycle, services publish asynchronous events to `RabbitMQ`. The `notification-service` consumes these events and sends automated emails to the respective users (e.g., "Your application was received," or "You have been shortlisted!").

---

## 📡 API Reference

Below is a detailed summary of the core REST API endpoints exposed by the business services. *Note: All requests should be routed through the API Gateway at `http://localhost:8080`.*

### User Management (`/api/users/**`)
* `POST /register`: Register a new user account.
* `POST /login`: Authenticate credentials and receive a JWT.
* `GET /me`: Retrieve the authenticated user's profile details.
* `DELETE /{email}`: Permanently delete a user profile.

### Job Management (`/api/jobs/**`)
* `POST /`: Create a new job posting (Recruiters only).
* `GET /`: Retrieve a paginated list of all active jobs.
* `GET /{id}`: Retrieve full details of a specific job.
* `GET /search`: Search for jobs using keyword matching.
* `GET /filter`: Filter jobs by parameters (e.g., salary, type, experience).
* `GET /location`: Find jobs based on geographic location.
* `GET /my-jobs`: Retrieve jobs posted by the currently authenticated recruiter.
* `PUT /{id}` / `DELETE /{id}`: Modify or delete an existing job posting.

### Application Processing (`/api/applications/**`)
* `POST /apply`: Submit a job application (accepts `multipart/form-data` for resume upload).
* `GET /my-applications`: View all applications submitted by the current candidate.
* `GET /job/{jobId}`: View all candidate applications for a specific job (Recruiters only).
* `GET /{id}`: View specific application details and metadata.
* `GET /{applicationId}/resume`: Retrieve the download URL for the candidate's uploaded resume from AWS S3.
* `DELETE /{id}/withdraw`: Allow a candidate to withdraw an active application.

### Candidate Screening (`/api/screening/**`)
* `POST /screen/{applicationId}`: Trigger a screening evaluation for a single application.
* `POST /screen-all/{jobId}`: Bulk screen all pending applications for a specific job.
* `GET /ranked/{jobId}`: Retrieve a list of candidates ranked by suitability score.
* `GET /top/{jobId}`: Get the absolute top-tier shortlisted candidates.
* `GET /status/{jobId}`: View aggregated screening summary statistics for a job posting.
* `GET /application/{applicationId}`: Get the detailed screening score breakdown for a specific application.

---

## 🚀 Setup & Installation Guide

You can run the Zaphire ATS in two ways: **Using Docker (Recommended)** or **Running Locally on your machine**.

### 1. Environment Configuration (Required for both)
Create a `.env` file in the root directory of the project and populate it with your secure credentials:
```env
AWS_ACCESS_KEY=your_aws_access_key
AWS_SECRET_KEY=your_aws_secret_key
GMAIL_USERNAME=your_email@gmail.com
GMAIL_APP_PASSWORD=your_app_password
```

---

### Method A: Running with Docker (Recommended)
The entire Zaphire ecosystem is fully containerized. You do not need to install Java, Node.js, or MySQL locally on your machine—everything runs seamlessly within Docker.

#### Prerequisites
* **Docker** & **Docker Desktop** installed.

#### Step-by-Step Instructions
1. Open your terminal in the project root directory.
2. Build and start the cluster in detached mode (background):
   ```bash
   docker-compose up --build -d
   ```
   > **Note:** The `--build` flag forces Docker to compile all 8 Spring Boot applications from source. Because this runs 8 parallel Java compilers, **it is highly CPU-intensive and may cause your laptop to heat up or lag for 3-5 minutes**. Once the build finishes, CPU usage will drop back to normal.
3. Wait for the containers to pass their health checks. You can monitor the startup by viewing the logs:
   ```bash
   docker-compose logs -f
   ```
4. To stop the cluster entirely, run:
   ```bash
   docker-compose down
   ```

---

### Method B: Running Locally (Without Docker)
If you wish to run the applications directly on your host machine for development or debugging, you must adhere to a strict startup order due to service dependencies.

#### Prerequisites
* **Java 17** installed and configured.
* **Node.js** (v16+) installed.
* **MySQL 8.0** running locally on port `3306` (with databases created: `users_db`, `jobs_db`, `applications_db`, `screening_db`).
* **RabbitMQ** running locally on port `5672`.

#### Step-by-Step Startup Order
Because these are interconnected microservices, **they must be started in the following exact sequence**, waiting for each to fully start before proceeding to the next:

1. **Start Infrastructure Services:**
   * Ensure your local MySQL and RabbitMQ instances are active first.

2. **Start `config-server` (Port 8888):**
   * *Dependency:* Start first - no dependencies.
   * Open `zaphire_backend/config-server` and run: `./gradlew bootRun`

3. **Start `eureka-server` (Port 8761):**
   * *Dependency:* Wait for `config-server`.
   * Open `zaphire_backend/eureka-server` and run: `./gradlew bootRun`

4. **Start `api-gateway` (Port 8080):**
   * *Dependency:* Wait for `eureka-server`.
   * Open `zaphire_backend/api-gateway` and run: `./gradlew bootRun`

5. **Start `user-service` (Port 8081):**
   * *Dependency:* Wait for `eureka-server`.
   * Open `zaphire_backend/user-service` and run: `./gradlew bootRun`

6. **Start `job-service` (Port 8082):**
   * *Dependency:* Wait for `eureka-server`.
   * Open `zaphire_backend/job-service` and run: `./gradlew bootRun`

7. **Start `application-service` (Port 8083):**
   * *Dependency:* Wait for `job-service`.
   * Open `zaphire_backend/application-service` and run: `./gradlew bootRun`

8. **Start `screening-service` (Port 8084):**
   * *Dependency:* Wait for `application-service`.
   * Open `zaphire_backend/screening-service` and run: `./gradlew bootRun`

9. **Start `notification-service` (Port 8085):**
   * *Dependency:* Requires RabbitMQ running.
   * Open `zaphire_backend/notification-service` and run: `./gradlew bootRun`

10. **Start React Frontend:**
   * Open `zaphire_frontend`.
   * Run: `npm install` then `npm start`.
   * *It will launch on port `3000`.*

---

### 3. Verify the Deployment
Once the deployment finishes (either via Docker or Locally), you can monitor the health of your cluster or access the various dashboards:

* **React Frontend:** [http://localhost:3000](http://localhost:3000)
* **API Gateway:** [http://localhost:8080](http://localhost:8080)
* **Eureka Service Registry:** [http://localhost:8761](http://localhost:8761)
* **RabbitMQ Management UI:** [http://localhost:15672](http://localhost:15672) *(Credentials: `guest` / `guest`)*

To view the real-time logs of a specific service in Docker (e.g., `application-service`), use:
```bash
docker-compose logs -f application-service
```

---

## 🛡️ Security & Best Practices
* **Secrets Management:** Sensitive AWS keys and SMTP passwords are never hardcoded in the repository. They are strictly injected via the `.env` file into the Spring Boot properties (`${AWS_ACCESS_KEY}`, etc.).
* **Ignore Configurations:** The `.gitignore` is properly configured to exclude all compiled classes (`**/build/`), `.gradle` caches, `node_modules`, and local `logs/` to keep the repository clean and performant. 

---
*Built with ❤️ for Modern Recruitment.*
