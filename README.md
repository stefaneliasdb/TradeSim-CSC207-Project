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
### Sequence Diagrams
---
## How to Run
1. Put your Twelve Data key in a `.env` file in the project folder: `TWELVE_DATA_API_KEY=your-key`
2. Run `app.Main`, with the run configuration's working directory set to the project folder (so `.env` is found).
   To use fixed offline prices instead, add the program argument `--demo`.
3. Create an account (it starts with USD 10,000 of simulated cash) or log in.
4. **Trade**: pick a stock to see its chart, then buy or sell whole shares.
   **Portfolio**: your holdings, market value and gain or loss.
   **Net Worth**: cash plus holdings, saved every minute while you are signed in.

Saved data (accounts, trades, net worth history) is kept in the `.tradesim` folder in your home directory.
---
## Notes
[Any additional project information]
