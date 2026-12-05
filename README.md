# TradeSim
## Team Information
### Team Members
- Stefan Elias Davidsson Berman
- Harris Tang
- Nuerlan Muheyati
- Gil Shamir
---
## Project Description
### Domain
TradeSim is a Java-based paper trading and portfolio analytics application developed using Clean Architecture and SOLID design principles. The platform aims to integrate real-time market data, simulated stock trading, portfolio management, and financial analytics, providing users with an interactive environment to explore financial markets and evaluate investment strategies.

---
## User Stories
### As a trader, I want to be able to view stocks and analytics live.
### As a trader, I want to be able to view the history of my networth on the trading app.
### As a trader, I want to be able to buy and sell stocks.
### As a trader, I want to view the amount and performance of each stock I own.
---
## Use Cases
### View live stock analytics.
### Display history of user's networth.
### Place a buy or sell order.
### View owned stocks and performance.
---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case |
|-------------|--------------|
| Stefan | View live stock analytics |
| Harris | Display history of user's networth|
| Nuerlan | Place a buy or sell order |
| Gil | View owned stocks and performance |
---
## Entities
### User
Represents a registered user. Stores userID, password, username, and amount of cash the user has.
### Stock
Represents a stock in the application, storing information such as its ticker symbol, company name, and price.
### Portfolio
Represents the amount of each stock you own, and its performance since you acquired it.
### Order
Represents a completed buy or sell transaction. Stores the order ID,
user ID, stock symbol, order type, quantity, execution price, and
execution time. Validates its inputs and calculates the total trade value.

---
## API Usage

**API Name:** Tickerbot

**Documentation:** [https://tickerbot.io/](https://tickerbot.io/)

**How it is used in the program:**  
The API retrieves real-time stock market data, such as share prices, which the TradeSim program uses to display up-to-date financial information to users.

---
## Design Diagrams
### UML Class Diagram
---

## How to Run

### Requirements
- Java JDK 21
- Maven (already included with IntelliJ IDEA)
- A free Twelve Data API key

Check that Java and Maven are installed by running these in a terminal:

```
java -version
mvn -version
```

If either command is not found, install it first:
- Java 21: [Adoptium Temurin 21](https://adoptium.net/)
- Maven: [maven.apache.org/install](https://maven.apache.org/install.html), or `brew install maven` on macOS

(If you only use IntelliJ, you can skip installing Maven.)

### 1. Clone the repository

```
git clone https://github.com/stefaneliasdb/TradeSim-CSC207-Project.git
cd TradeSim-CSC207-Project
```

### 2. Add your API key
1. Create a free account at [twelvedata.com](https://twelvedata.com/register) and copy your API key.
2. In the project root (the folder containing `pom.xml`), make a copy of `.env.example` and name it `.env`.
3. Open `.env` and replace the placeholder with your key:

```
TWELVE_DATA_API_KEY=your_api_key_here
```

`.env` is listed in `.gitignore`, so your key will not be committed. Do not commit it.
If the key is missing, the app will not start and shows `TWELVE_DATA_API_KEY is not configured`.

### 3. Run the app

Whichever option you use, run from the project root folder so the app can find `.env` and the database files.

**Option A: Command line (works with any editor)**

From the project root:

```
mvn compile
mvn exec:java -Dexec.mainClass=app.Main
```

**Option B: IntelliJ IDEA**
1. Open the project folder. IntelliJ will detect it as a Maven project.
2. Set the Project SDK to Java 21 (File → Project Structure).
3. Run `src/main/java/app/Main.java`.

**Option C: VS Code**
1. Install the "Extension Pack for Java" extension.
2. Open the project folder and wait for the Maven project to finish loading.
3. Open `src/main/java/app/Main.java` and click **Run** above the `main` method.

**Option D: Eclipse**
1. File → Import → Maven → Existing Maven Projects, and choose the project folder.
2. Right-click `app/Main.java` → Run As → Java Application.

### 4. Using the app
1. Sign up for an account, then log in.
2. New accounts start with $10,000 in cash.
3. From the home screen you can view stocks, buy and sell, see your portfolio summary, and view your net worth history.

### Running tests

```
mvn test
```
Enjoy TradeSim!
