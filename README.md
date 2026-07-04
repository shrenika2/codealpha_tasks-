# CodeAlpha Internship Tasks

A collection of premium desktop GUI applications built using standard Java Swing (JDK 21+) for the CodeAlpha Software Development Internship. 

All applications are styled with a modern dark theme inspired by the **Catppuccin Mocha** palette, featuring clean typography, custom rounded layout widgets, and interactive component states.

---

## 📂 Project Directory Structure

- **[GradeTrackerApp.java](GradeTrackerApp.java)**: Source code for the Student Grade Tracker GUI.
- **[ChatbotApp.java](ChatbotApp.java)**: Source code for the AI Interactive Chatbot GUI.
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

---

## 🛠️ Prerequisites

- **Java SE Development Kit (JDK) 21** or higher.
- A terminal or command-line interface.

---

## 🚀 Getting Started

### Task 1: Student Grade Tracker

1. **Compile**:
   ```bash
   javac GradeTrackerApp.java
   ```
2. **Run**:
   ```bash
   java GradeTrackerApp
   ```

### Task 3: Artificial Intelligence Chatbot

1. **Compile**:
   ```bash
   javac ChatbotApp.java
   ```
2. **Run**:
   ```bash
   java ChatbotApp
   ```
