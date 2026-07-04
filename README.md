# CodeAlpha Internship Tasks

A collection of premium desktop GUI applications built using standard Java Swing (JDK 21+) for the CodeAlpha Software Development Internship. 

All applications are styled with a modern dark theme inspired by the **Catppuccin Mocha** palette, featuring clean typography, custom rounded layout widgets, and interactive component states.

---

## 📂 Project Directory Structure

- **[GradeTrackerApp.java](GradeTrackerApp.java)**: Source code for the Student Grade Tracker GUI.
- **[StockTradingApp.java](StockTradingApp.java)**: Source code for the Stock Trading Platform GUI.
- **[ChatbotApp.java](ChatbotApp.java)**: Source code for the AI Interactive Chatbot GUI.
- **[HotelReservationApp.java](HotelReservationApp.java)**: Source code for the Hotel Reservation System GUI.
- **[chatbot_knowledge.txt](chatbot_knowledge.txt)**: Local serialized database storing chatbot brain knowledge FAQ pairs.
- **[.gitignore](.gitignore)**: Excludes compiled Java binary `.class` files from git version control.

---

## 📊 Task 1: Student Grade Tracker

An interactive dashboard that helps teachers input and track student grades, displaying real-time analytics.

### ✨ Features
- **Grade & Student CRUD**: Add, update, and delete student records. Input fields validate numeric scores (range: `0 - 100`).
- **Live Statistics Cards**: Dynamic recalculation of the total student count, class average grade (with letter grade representation), top performer, and lowest performer.
- **Zebra-Striped custom JTable**: Padded table cells with color-coded badges indicating letter grades:
  - **A** (Green), **B** (Blue), **C** (Yellow), **D** (Orange), **F** (Red).
- **Search Bar Filter**: Type in the top-right search box to filter student names dynamically.
- **Export Summary**: Generates and saves a detailed text summary report of the class statistics and grade distribution to the filesystem.
- **Demo Data Loader**: Populate the application instantly with mock student data.

### 🚀 Execution
```bash
javac GradeTrackerApp.java
java GradeTrackerApp
```

---

## 📈 Task 2: Stock Trading Platform

A desktop simulator modeling a real-time stock trading environment, enabling users to manage holdings, execute mock orders, and monitor returns.

### ✨ Features
- **Live Price Simulator**: Background Swing Timer updates market prices every 3 seconds using a random walk model. Prices blink green/red on shifts.
- **Full Portfolio Tracker**: Live recalculations of Portfolio Net Worth, Available Cash, Invested Value, and Profit/Loss (P&L%).
- **Holdings Management**: Monitor average cost basis, market valuation, and return percentages per stock.
- **Order Ticket Panel**: Instant trade tickets (BUY/SELL) with validation checking cash affordability and stock quantities.
- **Transaction Logs**: Audit logs capturing trade timestamp events.
- **Persistence**: Auto-saves and loads portfolio state from `portfolio_data.txt`.

### 🚀 Execution
```bash
javac StockTradingApp.java
java StockTradingApp
```

---

## 🤖 Task 3: Artificial Intelligence Chatbot

An interactive chat application featuring a hybrid NLP engine (TF-IDF Similarity + Rule-Based parsing) and dynamic training options.

### ✨ Features
- **Hybrid Chat Engine**:
  - **Rule-Based heuristics**: Handles greetings, feelings, jokes, and local time/date commands via regex matches.
  - **TF-IDF + Cosine Similarity Vector Space**: Preprocesses text (lowercase, tokenization, stop-words filtering, suffix stemming), calculates term frequency-inverse document frequency vectors, and uses Cosine Similarity to find the best matching question in the FAQ database.
- **Interactive Training**: Add new FAQ pairs via the side panel to dynamically expand the bot's knowledge base. The bot immediately retrains and updates.
- **Modern Message Bubble UI**: Scrollable message log with right-aligned blue bubbles for the user and left-aligned slate gray bubbles for the bot.
- **Quick Suggestions**: Buttons for testing common questions with a single click.
- **Persistent Knowledge Base**: Loads and saves trained FAQs from a local file (`chatbot_knowledge.txt`) so training is preserved across runs.

### 🚀 Execution
```bash
javac ChatbotApp.java
java ChatbotApp
```

---

## 🏨 Task 4: Hotel Reservation System

A desktop resort manager enabling users to filter room inventories, check availability, book rooms, simulate card payments, and manage cancellations.

### ✨ Features
- **Room Search & Filters**: Live filter rooms by Category (Standard, Deluxe, Suite) and Status (Available, Booked).
- **Simulated Payment Gateway**: Custom secure checkout checkout modal enforcing credit card formats and CVV numbers with process load bar animation.
- **Occupancy & Revenue Metrics**: Dashboards displaying occupied room counts, hotel occupancy rates (%), and total generated revenue.
- **Active Reservations Tab**: List of active reservations with check-in, nights, and total cost details.
- **Cancellation**: One-click booking cancellations releasing rooms back to inventory.
- **Persistence**: Auto-saves and loads room inventory states and bookings from `hotel_data.txt`.

### 🚀 Execution
```bash
javac HotelReservationApp.java
java HotelReservationApp
```

---

## 🛠️ Prerequisites

- **Java SE Development Kit (JDK) 21** or higher.
- A terminal or command-line interface.
