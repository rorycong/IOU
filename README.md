<p align="center">
  <img src="./CPEN LOGO.png" alt="Project Logo" width="200">
</p>



# IOU Money Splitter - Group 2 

## Source Code
All of the project's source code is organized within the `src/` folder for backend and desktop Java code, and the `frontend/` folder for the web interface. 
To help navigate the codebase, the software is structured into modules following the **Model-View-Controller (MVC)** architectural pattern. In MVC, **Models** store the data and business rules, **Views** render what the user sees, and **Controllers** handle user interactions and route requests:
### 1. `src/main/java/splitter/shared/` (Shared Data Models & Utilities)
This package contains code used by both the client and the server so that both sides agree on the format of messages and data:
* **Data Transfer Objects (DTOs)**: Immutable records such as `Credentials.java` (username and session token), `Bill.java` (details of an expense), `BillShare.java` (each member's share), `GroupSummary.java`, and `GroupSnapshot.java` (full state of a group).
* **Validation & Formatting**: `InputValidator.java` verifies user inputs (e.g., username character limits, group name formats, positive amounts), while `Formatting.java` safely formats cent values into standard currency strings (e.g., `1250` cents becomes `"$12.50"`).
* **Result Wrappers**: `Result.java` provides a consistent success/failure wrapper to return operation results with error messages instead of crashing.
### 2. `src/main/java/splitter/server/` (Backend Server)
The server runs in the background and acts as the central coordinator for all users:
* **`ServerMain.java`**: The main entry point that starts an HTTP web server on port `8080`. It serves the web application and handles REST API requests.
* **`model/`**: Contains core server-side logic:
  * `Group.java` & `GroupMember.java`: Maintain group membership, track who has left, and record bills.
  * `SplitCalculator.java`: Implements the math for splitting expenses using integer cents and computing minimal settlement transactions.
  * `GroupRepository.java` & `UserRepository.java`: Handle saving and loading data to persistent storage files in the `data/` directory.
  * `TokenGenerator.java` & `GroupCodeGenerator.java`: Securely generate login session tokens and 6-character group invite codes (e.g., `A3K9XZ`).
* **`controller/`**:
  * `UserApiController.java`, `GroupApiController.java`, `BillApiController.java`: Validate incoming HTTP requests from users and update the models.
  * `AuthGuard.java`: Verifies user tokens so unauthorized users cannot view or modify private group data.
  * `GroupLockManager.java`: Prevents race conditions when multiple users take action at the same time.
* **`SimpleJson.java`**: A lightweight, dependency-free JSON parser and serializer written to convert server data to and from web-standard JSON strings.
### 3. `src/main/java/splitter/client/` (Desktop Client & UI Models)
Contains the client-side MVC implementation:
* **`ClientMain.java`**: The entry point for running the standalone Java client.
* **`model/`**: Tracks local UI state (e.g., `SessionModel.java` holds the current login, `ConnectionModel.java` monitors network status, `BillFormModel.java` manages the create-bill input form).
* **`controller/`**: Translates user button clicks and form inputs into server calls (`AppController.java`, `BillActionController.java`, `GroupAdminController.java`, `ServerConnection.java`).
* **`view/`**: Renders screens and dialogs (e.g., `HomeView.java`, `GroupView.java`, `CreateBillView.java`, `MemberListView.java`).
### 4. `frontend/` (Modern Web Application)
A responsive Single-Page Application (SPA) that runs in any web browser on desktop or mobile:
* `index.html`: The HTML layout defining the screens (login, group dashboard, add bill modal, member list).
* `src/main.ts` & `src/api.ts`: TypeScript application code handling user interactions and sending REST API requests to the Java server.
* `src/style.css`: Clean, responsive modern styling with feedback banners, modal dialogs, and color-coded balances.
### 5. `src/test/java/splitter/` (Automated Test Suite)
Contains the complete automated test suite testing user management, group rules, bill calculations, balance settlements, and concurrency.
---

## Installation

*How does someone who wasn't involved in building the project install and run it? Write the steps for a classmate who is not familiar with your project or your tech stack: name what needs to be installed and don't skip steps. (Consider using Docker.)*

## Usage

*After the software is installed, how does someone use it? Explain what they do and what to expect, for a classmate who is not familiar with your project or your tech stack.*

## Testing

*How does someone run the tests automatically? What is and isn't tested? What is the code coverage for the project? Write this for a classmate who is not familiar with your project or your tech stack. The subsections below break this down.*

### Running the Tests

*How does someone run the tests automatically?*

### Testing Approach

*What is tested, and what is not?*

### Code Coverage

*How is code coverage determined, and what is the code coverage for the project? Report line coverage and branch coverage at a minimum.*

## Known Bugs

*What are the known bugs? List and describe each one so that a classmate who is not familiar with your project can understand it.*

## Contributions Statement

*What did each team member contribute to the project? The statement should be complete, and every student should write their own contributions.*
