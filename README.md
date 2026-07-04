# Student Grade Tracker

A modern, visually stunning desktop GUI application built using Java Swing (JDK 21+) to input, manage, and analyze student grades. The application features a sleek dark theme inspired by the Catppuccin Mocha palette, featuring clean typography, custom rounded widgets, real-time analytics cards, search filtering, and summary report exporting.

---

## ✨ Features

- **Grade & Student Management (CRUD)**: Easily add new students, update existing student names/scores, and remove entries. Includes input validation to ensure score bounds are `0 - 100`.
- **Real-Time Analytics Dashboard**:
  - **Total Students**: Total student records tracked.
  - **Class Average**: Dynamic average percentage score recalculation with letter grade mapping.
  - **Highest Score**: Highlights the top-performing student.
  - **Lowest Score**: Highlights students needing additional academic assistance.
- **Modern Dark UI Design**:
  - Zebra-striped custom `JTable` with padded cells.
  - Grade distribution highlights (A, B, C, D, F color-coded cell tags).
  - Modern input fields with focus indicators and hover-animated buttons.
- **Live Search**: Instantly filter table rows by typing in the search bar.
- **Export Summary Report**: Generates and saves a detailed text summary report of the class data (overall stats, grade distribution, and formatted student logs) to the local filesystem.
- **Demo Data Loader**: Pre-populate the app with mock records to preview dashboard stats immediately.

---

## 🛠️ Prerequisites

- **Java SE Development Kit (JDK) 21** or higher.
- A terminal or command-line interface.

---

## 🚀 Getting Started

### 1. Compile the Application
Open a terminal in the project directory (`d:\CodeAlpha`) and compile the source code:
```bash
javac GradeTrackerApp.java
```

### 2. Run the Application
Start the desktop interface:
```bash
java GradeTrackerApp
```

---

## 📂 Project Structure

- **[GradeTrackerApp.java](GradeTrackerApp.java)**: Core Java application containing:
  - Main application window, layout systems, and action event listeners.
  - **`Student`**: Data model representing name, ID, score, and letter grade calculation.
  - **`GradeManager`**: Handles student storage arrays and mathematical calculations.
  - **Custom GUI Widgets**: Includes `RoundedPanel`, `StatCard`, `ModernTextField`, `ModernButton`, and `StudentTableRenderer`.
- **[.gitignore](.gitignore)**: Excludes compiled Java binary `.class` files from version control.
- **[README.md](README.md)**: Project documentation (this file).
