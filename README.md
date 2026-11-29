# CertiVerify PS028 – How to run

React + Vite frontend and 6 Spring Boot microservices (Eureka, API Gateway, Auth, Application,
Certificate, Verification) with PostgreSQL. Runs from **VS Code** on Windows. You do not need STS or Docker.

## 1. Install once
- **JDK 21**: check with `java -version`
- **Node.js 18+**: check with `node -v`
- **PostgreSQL** (+ pgAdmin)
- Maven is **not** needed. `backend\mvnw.cmd` downloads it automatically.
- In VS Code, accept the recommended extensions popup (Java Extension Pack, Spring Boot tools).

## 2. Create the databases (once)
1. Open pgAdmin, right-click your server → **Query Tool**.
2. Open `database/create-databases.sql`, then press **F5**.

> Your PostgreSQL password is not `postgres`? Change `spring.datasource.password` in these 4 files:
> `backend/auth-service`, `application-service`, `certificate-service`, `verification-service` →
> `src/main/resources/application.properties`

## 3. Start everything
In the VS Code terminal, from the project folder:
```
scripts\start-all.bat
```
It checks Java, Node and PostgreSQL, then builds the backend. The first build downloads libraries and can take
5–10 minutes. Then it opens one labelled window per service, in order, and opens the website.

To stop everything: `scripts\stop-all.bat`. To check that your setup is ready: `scripts\check-setup.bat`.

| What | URL |
|---|---|
| Website | http://localhost:5173 |
| API Gateway (all API calls) | http://localhost:8080 |
| Eureka dashboard | http://localhost:8761 |

**Admin login:** `admin@certiverify.local` / `Admin@12345`. This account is created on the first start. The values
are in `auth-service/application.properties`.
Institutions create their own account on the **Register** page.

### Run by hand instead (one VS Code terminal each, in this order)
```
cd backend
.\mvnw.cmd -pl eureka-server spring-boot:run
.\mvnw.cmd -pl auth-service spring-boot:run
.\mvnw.cmd -pl application-service spring-boot:run
.\mvnw.cmd -pl certificate-service spring-boot:run
.\mvnw.cmd -pl verification-service spring-boot:run
.\mvnw.cmd -pl api-gateway spring-boot:run

cd frontend
npm install
npm run dev
```

## 4. Demo workflow
1. Register an institution, then **New application**.
2. Sign out, then sign in as admin → **Review applications** → open it → **Approve & issue certificate**.
3. Open the certificate. It has a QR code and an Ed25519 signature. Print / save it as PDF.
4. Open the verification link while logged out → **VALID**.
5. **Tamper test**: in pgAdmin, run this on `certiverify_verification`:
   `UPDATE trusted_credentials SET recipient_name = 'Fake Name';` → verify again → **INVALID**.
6. As admin, revoke a certificate → verify again → **REVOKED**.

## 5. Tests
```
cd backend
.\mvnw.cmd test
```
Integration tests use the `*_test` databases from step 2.

## 6. Common problems
| Problem | Fix |
|---|---|
| `password authentication failed` | Set your PostgreSQL password in the 4 `application.properties` files |
| `database ... does not exist` | Run `database/create-databases.sql` |
| `Port already in use` | `scripts\stop-all.bat` |
| Approve shows "certificate could not be issued" | Certificate or Verification Service is not running. Start it, then press **Retry issuance** |
| A service shows 503 right after start | Wait about 30 seconds until it appears in Eureka |

Development note: the JWT secret, the internal service key and the admin password in `application.properties`
are for local development only. Replace them before any real deployment.
