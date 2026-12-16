# Duck Store — Digital Harbor coding exercise

A warehouse management UI and store-quote API built with Java 21, Spring Boot 3.4.5, MySQL 8, React 18 and Vite 6.

**Local development uses your installed MySQL and Node.js. Docker is not required.** These instructions are written for Windows 10/11, PowerShell, IntelliJ IDEA and MySQL Workbench.

## 1. Prerequisites

Install or verify the following before opening the project:

| Tool | Required version | Verify |
|---|---|---|
| JDK | 21 | `java -version` and `javac -version` |
| Apache Maven | 3.9+ recommended | `mvn -version` |
| MySQL Server | 8.0.x (tested target: 8.0.46) | MySQL Workbench connection or `mysql --version` |
| Node.js | 20 LTS or newer | `node -v` |
| npm | Bundled with Node.js | `npm -v` |
| IntelliJ IDEA | Recent version with Java/Maven support | Open the backend Maven project |

Make sure the MySQL Windows service is running and listening on port `3306`. If MySQL uses a different port, update `DB_URL` as described below.

## 2. Extract and open the project

1. Extract the ZIP to a short local path, for example `C:\Projects\duck-store-solution`.
2. In IntelliJ IDEA, choose **File → Open** and select the `backend` folder (the folder containing `pom.xml`).
3. Import it as a Maven project if IntelliJ prompts you.
4. Under **File → Project Structure → Project**, select JDK 21 as the Project SDK.
5. Under **Settings → Build, Execution, Deployment → Build Tools → Maven → Runner**, select JDK 21.
6. Wait for Maven to download dependencies and finish indexing.

The `frontend` folder is a separate Node/Vite project. You can open it in a second IntelliJ window or use IntelliJ's terminal.

## 3. Create the local MySQL database and user

This refactor intentionally uses a separate database named `duckstore_refactor`; it does not modify the earlier `duckstore` database.

1. Open MySQL Workbench and connect to your local MySQL 8.0.46 instance as an administrative user (often `root`).
2. Open `backend/db-setup.sql` and execute the script. It creates the database, creates the local application user if needed, and grants access only to this database.

Equivalent SQL:

```sql
CREATE DATABASE IF NOT EXISTS duckstore_refactor
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'duck'@'localhost' IDENTIFIED BY 'duck';
GRANT ALL PRIVILEGES ON duckstore_refactor.* TO 'duck'@'localhost';
FLUSH PRIVILEGES;
```

3. Verify the database exists:

```sql
SHOW DATABASES LIKE 'duckstore_refactor';
```

4. Verify the application account can connect. In Workbench, create a separate connection using host `localhost`, port `3306`, username `duck`, password `duck`, then test the connection.

**Local credentials are deliberately simple and for development only.** Do not use `duck/duck` in a shared, staging or production environment. If you prefer an existing MySQL account, grant it privileges on `duckstore_refactor` and configure `DB_USER` / `DB_PASSWORD` below.

## 4. Configure the backend database connection

Defaults in `backend/src/main/resources/application.yml`:

- JDBC URL: `jdbc:mysql://localhost:3306/duckstore_refactor?createDatabaseIfNotExist=true`
- Database user: `duck`
- Database password: `duck`
- Backend port: `8080`

To override settings for the current PowerShell window, set environment variables before starting Spring Boot:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/duckstore_refactor?createDatabaseIfNotExist=true"
$env:DB_USER = "duck"
$env:DB_PASSWORD = "duck"
```

If your MySQL server uses another port, replace `3306` in `DB_URL`. The database and user must exist and the user must have privileges on the database.

For local development, Hibernate uses `ddl-auto=update` to create/update tables. For a production deployment, use Flyway or Liquibase migrations, set `DDL_AUTO=validate`, store credentials in a secrets manager, use TLS where appropriate, and grant only required database privileges.

## 5. Build and test the backend

Open PowerShell in the `backend` directory (the directory containing `pom.xml`):

```powershell
mvn -version
mvn clean test
```

A successful run ends with `BUILD SUCCESS`. To see a test summary, inspect the Maven output or files under `target/surefire-reports`.

In IntelliJ, you can also open the Maven tool window and run **Lifecycle → clean**, followed by **Lifecycle → test**.

## 6. Start the backend

From the `backend` directory:

```powershell
mvn spring-boot:run
```

Alternatively, run `DuckStoreApplication.java` from IntelliJ. The API should start at `http://localhost:8080` and connect to `duckstore_refactor`.

If startup fails, check:

- MySQL service is running and port `3306` is correct.
- Database `duckstore_refactor` and user `duck` exist.
- `DB_USER`, `DB_PASSWORD` and `DB_URL` are correct in the current terminal / IntelliJ Run Configuration.
- Port `8080` is not already occupied.

After the first successful startup, inspect tables in Workbench:

```sql
USE duckstore_refactor;
SHOW TABLES;
```

Hibernate creates the entity tables on startup in this local development configuration.

## 7. Start the React frontend

Open a **second** PowerShell terminal in the project root, then:

```powershell
cd frontend
npm install
npm run dev
```

Vite prints the local development URL. Open **http://localhost:5173**. Keep both terminals running: the frontend uses the backend at `http://localhost:8080`.

To stop either process, press `Ctrl+C` in its terminal.

## 8. Test the REST APIs in IntelliJ

1. Keep the backend running.
2. Open `backend/requests.http` in IntelliJ IDEA.
3. Click the green run icon beside a request. IntelliJ's built-in HTTP Client executes the request and displays the response.
4. For the edit and delete examples, replace `{{duckId}}` with the UUID returned by the add request. Alternatively, copy the UUID from the list response.

Main endpoints:

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/ducks?page=0&size=20` | Paginated active warehouse records |
| POST | `/api/ducks` | Add quantity or merge an existing variant |
| PUT | `/api/ducks/{uuid}` | Update price and quantity; color and size remain unchanged |
| DELETE | `/api/ducks/{uuid}` | Logical delete |
| POST | `/api/store/quote` | Calculate a quote; does not reserve/decrement stock |

The add endpoint accepts an `Idempotency-Key` header. Use the same key and identical request body to simulate a retry; use a new key for a genuinely new stock addition.

## 9. Manual business-flow verification

Use `backend/requests.http` as the executable examples. Verify the following in order:

1. **Create:** Add Red / Large / USD 12.50 / quantity 10. Confirm the response contains a UUID.
2. **Merge:** Add the same color, size and price with quantity 7 and a different idempotency key. The active record should have quantity 17, not two records.
3. **Idempotent retry:** Re-send the exact first POST with its original key and body. It should replay the stored response and must not increment quantity again.
4. **Idempotency conflict:** Reuse that key with a changed body. Expect HTTP 409 and no quantity change.
5. **Edit:** Update only price and quantity using the UUID. Attempt to change a variant to another existing `(color,size,price)` combination; expect HTTP 409.
6. **Delete:** Delete a record and verify it no longer appears in the active list. The row remains in the database as a logical delete.
7. **Pagination:** Request `page=0&size=20`, then another page if enough records exist. Try a size over 100 and verify validation rejects it.
8. **Store quote:** Submit a valid color, size, quantity, country and shipping mode. Check package type, protection, itemized pricing and total against the assignment rules.

Useful database checks (adjust values to match the request you submitted):

```sql
USE duckstore_refactor;
SELECT id, color, size, price, quantity, deleted
FROM ducks
WHERE color = 'Red' AND size = 'Large' AND price = 12.50;
```

The idempotency records can be inspected with:

```sql
SHOW TABLES;
```

Use the actual idempotency table name shown by MySQL if you need to inspect stored request keys. Do not manually modify these records during normal testing.

## 10. Verify concurrent quantity merge against MySQL

Unit tests that mock the repository cannot prove MySQL's unique-index and locking behavior. Perform this integration check against your local MySQL instance:

1. Choose one `(color,size,price)` combination not already present, or clean up the test row first.
2. Send two POST requests at nearly the same time with the same variant but **different** `Idempotency-Key` values and quantities such as 20 and 30.
3. Query the row in MySQL. There must be one active variant row with the combined quantity increment (50, plus any pre-existing quantity).

The database unique constraint arbitrates conflicting inserts. The native MySQL upsert performs `quantity = quantity + incoming_quantity` as one database statement, avoiding a Java read-modify-write sequence that could lose an increment. The SQL is intentionally MySQL-specific.

## 11. Automated test coverage

Run `mvn clean test`. The current test suite covers pricing boundaries and breakdowns, country surcharge rules, packaging/protection combinations, warehouse service behavior, idempotent replay/key misuse, logical deletion and natural-key edit conflicts.

The local manual checks above are still required for actual MySQL integration and concurrent upsert behavior. A passing unit-test suite alone does not demonstrate database-level concurrency correctness.

## 12. Design decisions and scope

- **UUID identifiers:** generated by Hibernate and stored as `CHAR(36)`. UUIDs support decentralized ID generation; `BIGINT` is smaller and often more index-efficient for a single relational database. UUID is a considered trade-off, not a universal default.
- **Natural-key invariant:** MySQL enforces uniqueness for `(color,size,price)`. Add uses one atomic `INSERT ... ON DUPLICATE KEY UPDATE` statement. A matching deleted row is revived and quantity is incremented.
- **Idempotency:** the key, request hash and stored response are persisted transactionally with the stock merge. Same key + same payload replays the response; same key + different payload returns 409. If the header is omitted, each POST is a new addition.
- **Pagination:** listing is bounded and stable (`page`, `size`, maximum size 100), sorted by quantity and UUID.
- **Pricing:** `BigDecimal` and `DECIMAL` are used for monetary values. Bulk, packaging and destination percentages are calculated against the original merchandise subtotal; freight is added separately. Rounding is explicit.
- **Price resolution:** when more than one active price exists for a requested color and size, the lowest active price is selected and identified in the quote response.
- **Transactions:** write operations use transaction boundaries to keep related database changes consistent; read operations are read-only.
- **Interfaces:** contracts are used for application boundaries and replaceable policies. An interface is not added to every internal implementation without a substitution/testing reason.
- **Logging/errors:** logs include request identifiers and operational context, not credentials or full request bodies. API errors use structured problem responses; natural-key and idempotency conflicts return HTTP 409.
- **Quote behavior:** quote calculation does not reserve stock or decrement warehouse quantity. Authentication, authorization, rate limiting, production deployment, and idempotency-record retention cleanup are outside this exercise's current scope.

