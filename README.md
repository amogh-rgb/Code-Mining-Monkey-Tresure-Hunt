# 🐵 Code Mining Game 🎮

An **interactive Java Swing game** with **MySQL integration**, animations, emojis, and coding quiz challenges. Players guide a monkey 🐵 across hidden rocks to find the treasure 💎 while avoiding traps 💀, collecting bananas 🍌, and answering coding MCQs.

---

## ✨ Features

* 🎨 **Beautiful & Animated UI** with emojis, cube-like blocks, emoji rain, and themes (Light, Dark, Colorful).
* 🐵 **Monkey Movement Animation** – monkey highlights its position and leaves a trail.
* 💖 **Life System** (3 lives by default) instead of moves.
* ⚡ **Game Elements**:

* Rocks 🪨 (hidden by default)
* Traps 💀 (reduce life) in **1:4 ratio**
* Bananas 🍌 (bonus life)
* Treasure 💎 (win condition)
* 📚 **Random Java Questions** (MCQs + simple coding questions) – pulled from DB or fallback set.
* 🛡 **Surprise Shield Power-Up** (chance-based).
* 🔥 **Combo Rewards** – every 3 correct answers = +1 life.
* 🏆 **Leaderboard with Emojis** – tracks scores & achievements.
* 📊 **Colorful Progress Bar** to show progress.
* 💻 **MySQL Database Integration** (store users, login/register, questions, leaderboard).
* 🎶 **Interactive Animations** – emoji rain on correct/incorrect answers, bouncing window, button effects.

---

## 🛠️ Prerequisites

* Java **JDK 8+**
* MySQL (running locally or remote)
* MySQL Connector/J (example: `mysql-connector-j-9.4.0.jar`)

---

## 🗄️ Database Setup

1. Open MySQL and create database:

   ```sql
   CREATE DATABASE code_mining_db;
   USE code_mining_db;
   ```

2. Create `users` table:

   ```sql
   CREATE TABLE users (
       id INT AUTO_INCREMENT PRIMARY KEY,
       username VARCHAR(50) UNIQUE NOT NULL,
       password VARCHAR(50) NOT NULL
   );
   ```

3. Create `questions` table (for Java MCQs):

   ```sql
   CREATE TABLE questions (
       id INT AUTO_INCREMENT PRIMARY KEY,
       question TEXT NOT NULL,
       option1 VARCHAR(100),
       option2 VARCHAR(100),
       option3 VARCHAR(100),
       option4 VARCHAR(100),
       answer VARCHAR(100)
   );
   ```

4. (Optional) Insert some sample questions:

   ```sql
   INSERT INTO questions (question, option1, option2, option3, option4, answer) VALUES
   ("Which keyword is used to inherit a class in Java?", "super", "this", "extends", "implements", "extends"),
   ("Which method is the entry point in Java?", "start()", "main()", "run()", "execute()", "main()");
   ```

---

## 🚀 Running the Project

1. Compile:

   ```sh
   javac -cp ".;mysql-connector-j-9.4.0.jar" DBConnection.java LoginRegister.java CodeMiningGame.java
   ```

2. Run:

   ```sh
   java -cp ".;mysql-connector-j-9.4.0.jar" LoginRegister
   ```

---

## 🎮 How to Play

1. **Login/Register** to enter the game.
2. The monkey 🐵 starts at the first block.
3. Click a rock 🪨 → answer a **Java question**.

   * ✅ Correct = move ahead, +score, possible bonus.
   * ❌ Wrong = lose life, emoji rain 💥💀.
   * 🍌 Banana = extra life.
   * 💀 Trap = lose life.
   * 💎 Treasure = You win! 🎉
4. Game ends when:

   * Lives = 0 (Game Over 💀)
   * Treasure found (Win 🎉).

---

## 📈 Future Improvements

* 🔊 Add sound effects (correct, wrong, treasure found).
* 🎭 Add character skins for monkey 🐵.
* 🌍 Multiplayer or online leaderboard.
* 📱 Port to JavaFX or mobile-friendly version.
