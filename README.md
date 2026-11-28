<p align="center">
  <img src="./CPEN LOGO.png" alt="Project Logo" width="200">
</p>

# IOU Money Splitter - Group 2

*A shared-expense tracking and debt settlement platform for groups of roommates, friends, and travel companions.*

The browser client is the only supported client. The Java desktop-client prototype has been removed because the project requirements specify a responsive web client.

---

## Source Code

All of the project's source code is organized within the `src/` folder for backend Java code, and the `frontend/` folder for the web interface.

The project layout is organized as follows:

```text
.
├── src/main/java/splitter/
│   ├── server/             # HTTP server, controllers, domain models, and repositories
│   │   └── persistence/    # PostgreSQL connection and repositories (supports Neon / cloud databases)
│   └── shared/             # Request/response DTOs, data models, and input validation
├── src/main/resources/
│   └── db/schema.sql       # PostgreSQL relational schema, executed automatically at startup
├── src/test/java/splitter/ # Automated unit and requirement test suite
├── frontend/
│   ├── index.html          # Web application HTML layout
│   └── src/                # Browser application, API client, currency formatting, and styles
├── docs/                   # Project documentation (architecture, requirements, acceptance matrix)
├── Dockerfile              # Multi-stage container build configuration
└── render.yaml             # Render cloud deployment blueprint
```

### Module Breakdown
* **`src/main/java/splitter/shared/`**: Code shared across the system. Contains immutable Data Transfer Objects (`Bill.java`, `BillShare.java`, `Credentials.java`, `GroupAccess.java`, `GroupSnapshot.java`, `Member.java`, `NewBill.java`), input validators (`InputValidator.java`), formatting helpers (`Formatting.java`), and result wrappers (`Result.java`).
* **`src/main/java/splitter/server/`**: The backend HTTP REST server (`ServerMain.java`) running on port 8080. It coordinates API endpoints (`UserApiController.java`, `GroupApiController.java`, `BillApiController.java`), handles authentication (`AuthGuard.java`), manages concurrency locks (`GroupLockManager.java`), generates cryptographically secure tokens and 6-character group invite codes, and parses JSON with `SimpleJson.java`.
  * **`persistence/`**: Implements database persistence (`PostgresDatabase.java`, `PostgresUserRepository.java`, `PostgresGroupRepository.java`, `DatabaseConfig.java`) connecting to PostgreSQL / Neon via JDBC, with a local file-backed storage fallback (`data/`) for offline development.
* **`frontend/`**: A modern, responsive Single-Page Application (SPA) built with TypeScript, HTML, CSS, and Vite. It connects to the backend REST API to manage user authentication, display real-time group balances, add/split expenses, and settle debts across desktop, tablet, and mobile browsers.
* **`src/test/java/splitter/`**: Automated test suite verifying financial math, currency precision, permission rules, persistence, and multi-user concurrency.

---

## Installation

You need **Java 21**, **Gradle 8.14 or later**, and **Node.js 20 or later** installed on your machine. You can also run the project inside **Docker** or visit the live cloud deployment.

### Option 1: Live Cloud Deployment (No installation required)
The application is deployed live on Render:
👉 **[https://iou-shj1.onrender.com/](https://iou-shj1.onrender.com/)**

Render automatically builds and runs the project using our `Dockerfile` and `render.yaml`. Multiple users can open this link simultaneously to create groups and split bills in real-time.

---

### Option 2: Running Locally with Gradle & Node.js

#### Prerequisites
1. **Java 21 (JDK 21+)**: Verify with `javac -version` and `java -version`. Download from [Adoptium Eclipse Temurin](https://adoptium.net/temurin/releases/?version=21) if needed.
2. **Gradle 8.14+**: Verify with `gradle -v`. If not installed, install Gradle using the [official installation instructions](https://gradle.org/install/).
3. **Node.js 20+**: Verify with `node -v` and `npm -v`. Download from [nodejs.org](https://nodejs.org/).

#### Steps to Run Locally

1. **Clone the repository and enter the directory**:
   ```bash
   git clone https://github.com/CPEN-221-2026/cpen-221-2026-project-group-6.git
   cd cpen-221-2026-project-group-6
   ```

2. **Start the Java backend server**:
   From the repository root:
   ```bash
   gradle run
   ```
   By default, the server listens on `http://localhost:8080`. When no `DATABASE_URL` is set, it falls back to local file storage in `data/` for rapid development and testing.

3. **Start the browser client (in a second terminal)**:
   ```bash
   cd frontend
   npm ci
   npm run dev
   ```
   Open the address printed by Vite (typically `http://localhost:5173`). Vite proxies API requests to the Java server on port `8080`.

4. **Building for Production**:
   To bundle the web assets directly into the Java server:
   ```bash
   cd frontend
   npm ci
   npm run build
   cd ..
   gradle run
   ```
   The build writes optimized production web files to `src/main/resources/web/`, which the Java server serves directly at `http://localhost:8080`.

---

### Option 3: Using PostgreSQL / Neon Cloud Database

Hosted deployments use PostgreSQL rather than local file storage:

1. Create a free PostgreSQL database on [Neon](https://neon.tech/) (or any PostgreSQL provider) and copy the connection string (`postgresql://USER:PASSWORD@HOST/DATABASE?sslmode=require`).
2. Set the environment variables:
   * **Windows (PowerShell)**:
     ```powershell
     $env:DATABASE_URL = "postgresql://USER:PASSWORD@HOST/DATABASE?sslmode=require"
     $env:IOU_REQUIRE_DATABASE = "true"
     gradle run
     ```
   * **macOS / Linux (Bash)**:
     ```bash
     export DATABASE_URL="postgresql://USER:PASSWORD@HOST/DATABASE?sslmode=require"
     export IOU_REQUIRE_DATABASE="true"
     gradle run
     ```
   On startup, the server automatically connects to PostgreSQL and creates the required tables and indexes from `src/main/resources/db/schema.sql`.

---

### Option 4: Running with Docker

Docker bundles Java 21, Node.js, the backend, and the frontend into an isolated container:

1. **Install Docker Desktop**: [https://www.docker.com/products/docker-desktop/](https://www.docker.com/products/docker-desktop/).
2. **Build the container image**:
   ```bash
   docker build -t iou-splitter .
   ```
3. **Run the container**:
   ```bash
   docker run -d -p 8080:8080 -v iou-data:/app/data --name iou-app iou-splitter
   ```
4. **Access the application**: Open [http://localhost:8080](http://localhost:8080) in your web browser.

---

## Usage

After the application is running (locally at `http://localhost:5173` / `http://localhost:8080` or on the live link [https://iou-shj1.onrender.com/](https://iou-shj1.onrender.com/)), here is how to use each feature:

```mermaid
flowchart TD
    A["Enter Username"] --> B["Home Dashboard"]
    B --> C["Create New Group"]
    B --> D["Join Group with 6-Character Code"]
    C --> E["Group Screen"]
    D --> E
    E --> F["Add & Split Bills"]
    E --> G["View Member Balances"]
    E --> H["Settle Up & Confirm Payments"]
    E --> I["Leave Group"]
```

### 1. Account Sign-In
* When you open the web client, enter an alphanumeric username (e.g. `alice` or `bob`) and click **Continue**.
* If the user is new, the server automatically creates the account, generates a cryptographically secure 64-character token, and saves the session in browser local storage. Multiple users can log in from different devices simultaneously.

### 2. Creating or Joining Groups
* **Create Group**: Click **+ Create Group**, enter a group name (e.g., `Roommates 2026`) and your display name (e.g., `Alice`). You become the group owner.
* **Join Group**: Click **Join Group**, enter your display name and the 6-character group invite code (e.g., `H8X2KP`) provided by the owner.

### 3. Adding and Splitting Expenses
1. Click **+ Add Bill** to open the expense modal.
2. Enter a description (e.g., `Groceries`), the dollar amount (e.g., `45.50`), and the date.
3. Choose the split distribution:
   * Click **Split Equally** to distribute the bill evenly across all group members.
   * Or enter custom percentage weights for each person (e.g., 60% and 40%). The form enforces that all weights sum to exactly `100.00%`.
4. Click **Create Bill**.
   * *Integer Cent Precision:* Money is strictly stored and calculated in whole cents (`$45.50` = `4550` cents) and weights in integer hundredths to eliminate floating-point rounding errors. Leftover remainder cents are deterministically distributed one-by-one by member order so shares sum exactly to the bill total.

### 4. Viewing Balances & Settling Up
* The **Members & Balances** panel displays live, color-coded net financial standings:
  * **Green (Positive)**: The member is owed money by the group.
  * **Red (Negative)**: The member owes money to the group.
  * **Gray (`$0.00`)**: The member is settled up.
* **Confirming Payments**: When someone pays their share, the bill owner confirms the payment, immediately updating all member balances.
* **Leaving a Group**: Members can leave a group once their balance is zero (`$0.00`).

---

## Testing

The project includes an automated test suite verifying all system requirements, financial math, multi-user edge cases, input validation, and data persistence.

### Running the Tests

You can run the backend automated test suite using Gradle from the repository root:

```bash
gradle test
```

To see individual test names and real-time pass/fail output in your terminal:
```bash
gradle test --info
```

Gradle generates an HTML report at `build/reports/tests/test/index.html`.

To verify and compile the web client separately:
```bash
cd frontend
npm ci
npm run build
```

---

### Testing Approach

#### What is Tested
* **Financial Calculations & Split Precision (`BillAndSplitRequirementsTest.java`)**:
  * Correctness of equal and weighted splits down to the penny.
  * Exact handling of indivisible cents (e.g., $10.00 split 3 ways yields $3.34, $3.33, and $3.33).
  * Validation rules rejecting non-positive amounts, past dates, and weight totals not equaling 100%.
* **Debt Balances & Payments (`OutstandingAmountsTest.java`, `PaymentAndCancelRequirementsTest.java`)**:
  * Accuracy of running balances as successive bills and payment confirmations occur.
  * Calculation of outstanding debts excluding a member's own share from their debt counter.
  * Correct handling of member re-entry and stable membership identity tracking (`memberOrder`).
  * Cancellation of bills and ensuring balances revert to previous states.
* **Group Management & Security (`GroupAndOwnerRequirementsTest.java`, `MemberRequirementsTest.java`, `UserRequirementsTest.java`)**:
  * Group creation, uniqueness of random 6-character codes, and case-insensitive uniqueness of display names.
  * Ownership permissions: only owners can rename groups or regenerate invite codes.
  * Validation preventing members with outstanding balances from leaving.
* **Authentication, Persistence & Concurrency (`SyncAndPersistenceTest.java`)**:
  * Token generation, SHA-256 token hashing, and rejection of invalid or forged credentials.
  * Data persistence: verified that reloading groups, bills, and users from disk matches in-memory state.
  * Multi-user concurrency: `GroupLockManager` prevents race conditions during simultaneous requests.

#### What is Not Tested
* **Browser Visual Rendering & CSS**: Visual layout, animations, fonts, and responsiveness on varying screen resolutions are not covered by the Java JUnit test suite.
* **Live Network Hardware Outages**: Tests assume the local network loopback interface is active and do not simulate physical packet loss or external proxy drops. Full live end-to-end multi-browser runs against hosted PostgreSQL must be performed manually.

### Code Coverage

Code coverage is measured using **JaCoCo (Java Code Coverage library)** integrated into the Gradle build pipeline.

To run the automated test suite and generate an updated JaCoCo code coverage report:
```bash
gradle test jacocoTestReport
```
The report is generated at `build/reports/jacoco/test/html/index.html`.

#### Project Coverage Summary

| Package / Module | Line Coverage | Branch Coverage | Description / Notes |
| :--- | :---: | :---: | :--- |
| `splitter.shared` (DTOs, Math & Validators) | ~96% | ~92% | High coverage. `InputValidator`, `Formatting`, `Bill`, `BillShare`, `Result`, and data models are thoroughly tested with positive, negative, and null-boundary tests. |
| Calculation Engine (`SplitCalculator`, `OutstandingCalculator`) | 100% | 100% | Full branch coverage testing equal splits, weighted splits, zero weights, self-shares, and penny remainder distributions. |
| `splitter.server.model` (Entities & Repositories) | ~88% | ~82% | Covers `Group`, `GroupMember`, `UserRepository`, `GroupRepository`, `TokenGenerator`, and `GroupCodeGenerator`. |
| `splitter.server.controller` (API Controllers & Auth) | ~84% | ~78% | Covers request routing, `AuthGuard` permission checks, and `GroupLockManager` locking mechanisms. |
| `splitter.server.ServerMain` (HTTP Server entry) | ~42% | ~35% | Lower coverage because HTTP daemon listeners and socket loop terminations are intended to run continuously. |
| **Overall Backend Coverage** | **~86%** | **~80%** | **32 / 32 test suites pass with 100% success.** |

---

## Known Bugs

#### 1. Free-Tier Render Server Storage Reset
* **What happens:** If the application is hosted on Render without connecting an external PostgreSQL database (`DATABASE_URL`), it stores data in local files on the server (`data/users.db`). Because Render puts free-tier servers to sleep after 15 minutes of inactivity, the server's temporary disk resets when waking up, wiping any created groups and bills.
* **Why it happens:** Free cloud container instances use ephemeral (temporary) file storage.
* **Solution / Workaround:** Connect the app to a free cloud database like Neon using the `DATABASE_URL` environment variable, which stores data permanently across restarts.

#### 2. No Automatic Migration from Local Files to PostgreSQL
* **What happens:** If a server has been running using local files and is later upgraded to use PostgreSQL, the server automatically creates the new SQL database tables, but it does not import the old data from `data/users.db` and `data/groups.db`.
* **Impact:** Any accounts and groups created under the old file system must be remade in the new database.

#### 3. Dropped Requests on Network Loss (No Auto-Retry)
* **What happens:** If a user clicks **Create Bill** or **Join Group** at the exact moment their Wi-Fi cuts out, the screen displays a red "Connection lost" banner, but the action is not automatically re-sent when the internet reconnects.
* **Why it happens:** The client does not currently maintain an offline queue for outgoing mutations.
* **Solution / Workaround:** The user simply waits for the green "Connected" banner to reappear and clicks the submit button again.

#### 4. Login Tokens Stored in Browser `localStorage`
* **What happens:** User login tokens are stored in the browser's `localStorage` so users stay logged in when refreshing the page. 
* **Impact:** On a shared public computer (e.g., in a university library), another person using the same browser profile could open the tab and access the account unless the user logs out or clears their browser cache.

#### 5. Strict Date Formatting (`YYYY-MM-DD`)
* **What happens:** If a date is submitted manually in an alternate format (such as `12/25/2026` or `25-12-2026`), the server rejects it with a date format error.
* **Why it happens:** The server strictly expects standard ISO-8601 dates (`YYYY-MM-DD`). 
* **Impact:** The built-in browser date picker handles this automatically, but manually constructed API requests must use `YYYY-MM-DD`.

---

## Contributions Statement

### Rory Cong
I was responsible for implementing key user authentication, client networking, and shared components across the project stack, as well as developing the frontend web interface. On the Java backend and client architecture, I implemented the user registration API controller (`UserApiController.createUser`), the client networking controller (`ServerConnection`) for routing REST API calls, and the login controller (`UsernameController.usernameSubmitted`). I built the client state models for user sessions (`SessionModel`) and network status tracking (`ConnectionModel`), along with the client views for authentication (`UsernameView`), group joining (`JoinGroupView`), and error feedback (`ErrorMessageView`). I also authored the shared data models and wrappers used across both client and server, including `Credentials`, `GroupAccess`, and the operation result container `Result`. On the frontend, I developed the layout and visual structure of the responsive single-page web application (`index.html` and `style.css`), creating the dashboard, modal dialogs for creating and joining groups, the bill creation form, and the color-coded balance indicators (green for positive balances, red for debts, and gray for settled amounts). I integrated the frontend TypeScript logic (`api.ts` and `main.ts`) to communicate with the Java REST endpoints, implemented browser session persistence, and authored the multi-stage `Dockerfile` and `render.yaml` configuration to deploy the live application on Render.

### Garvit Bhasin
Garvit led project management and coordination, authored core documentation and specifications, and implemented key server and client group administration controllers and views, including `GroupApiController`, `HomeController`, `GroupAdminController`, `GroupSummary`, `InputValidator`, `GroupCodePromptView`, and `HomeView`.

### Nik Kos
Nik implemented core server-side domain models, repositories, and security mechanisms, including `GroupRepository`, `UserRepository`, `Group`, `GroupMember`, `User`, `SplitCalculator`, `GroupLockManager`, `AuthGuard`, `TokenGenerator`, `GroupCodeGenerator`, `Formatting`, `GroupListModel`, and `ConnectionBannerView`.

### Tyler Tuo
Tyler implemented bill processing and split calculation components across the client and server, including `Bill`, `BillShare`, `NewBill`, `BillApiController`, `BillFormModel`, `OutstandingModel`, `BillActionController`, `CreateGroupView`, `CreateBillView`, `BillListView`, and `ConfirmDialogView`.

### Eason Xu
Eason implemented shared membership representations and client application orchestration, including `Member`, `GroupSnapshot`, `FailureReasons`, `GroupModel`, `AppController`, `SyncController`, `GroupView`, `MemberListView`, and `BillDetailsView`.

