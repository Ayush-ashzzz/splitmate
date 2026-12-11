# SplitMate — Smart Expense Manager

SplitMate is a local, single-user Spring Boot application for personal expense tracking and group bill splitting. The frontend is served by Spring Boot and uses plain HTML, CSS, and JavaScript.

## Requirements

- Java 26
- MySQL 8 or compatible server
- Maven wrapper included in this project

## Run locally

1. Start the MySQL Server service. MySQL Workbench is a client and does not start the server.
2. Provide credentials for your local MySQL account in a PowerShell terminal. Use your own password; credentials are not committed to the project:

   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "your-local-mysql-password"
   ```

   The default URL creates the `splitmate_db` database when necessary. To use a different local connection URL, set `DB_URL`.
3. From the project root, run:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

4. Open [http://localhost:8080](http://localhost:8080). The animated splash screen leads directly to the dashboard; no account or login is required.

Hibernate creates/updates the existing group schema and creates `personal_expenses` on startup. Back up your database before applying schema changes to important data.

## Run tests

```powershell
.\mvnw.cmd clean test
```

Tests use the `test` profile and an in-memory H2 database, so MySQL is not required for the test suite.

## Features

- Personal expense create/edit/delete, category and date filters, search, sorting, and spending analytics.
- Group creation, named members, shared expenses, equal/custom/percentage splits, balances, and settlements.
- Combined personal/group transaction history and a database-backed dashboard.
- Responsive sidebar, animated splash, light/dark theme, and SVG charts rendered from API data.

This application is designed for a trusted local machine and intentionally has no login or multi-user access controls. MySQL connection settings can be supplied through `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
