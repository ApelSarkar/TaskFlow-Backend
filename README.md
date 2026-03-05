# TaskFlow — Backend (Spring Boot)

## Requirements

- Java 17+ or Higher
- Maven 3.8+ or Higher
- MySQL 8.0+ or Higher

## Database Setup

Create the database in MySQL:
```sql
CREATE DATABASE task_management_db CHARACTER SET utf8mb4;
```

## Configuration

Open `src/main/resources/application.properties` and update:
```properties
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
jwt.secret=YourLongRandomSecretKeyAtLeast256BitsLong
```

## Available Commands

### `mvn spring-boot:run`

Runs the backend in development mode.
Open [http://localhost:8080](http://localhost:8080) to access the API.

### `mvn clean install`

Builds the project and downloads all dependencies.
Run this once before starting for the first time.

### `mvn test`

Runs all unit tests.
Expected result: `Tests run: 6, Failures: 0, Errors: 0`

## Connecting to Frontend

Make sure this is set in `application.properties`:
```properties
app.cors.allowed-origins=http://localhost:3000
```

This allows the React frontend running on port 3000 to communicate with this backend.
