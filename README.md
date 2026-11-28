# Java Swing Quiz App

A desktop quiz competition application built with **Java Swing**, using OOP concepts, collections and file handling. Developed for the quiz competition at Sri Sankara Arts and Science College.

## Features

- Student registration and login
- Role-based access (Student and Admin)
- Timed quiz: 30 seconds per question, auto-advances when time is over
- Questions shown in random order every attempt
- Live countdown with a color-changing progress bar
- Results saved automatically with date and time
- Admin dashboard with a ranked list of all students' scores and percentages
- Custom-styled UI (gradient panels, rounded buttons, hover effects)

## Screenshots

### Login Page
![Login](01-login.png.png)

### Quiz Page
![Quiz](02-qustions.png.png)

### Admin Dashboard
![Admin](03-admin.png.png)

## Technologies Used

- Java (Core Java, OOP, Collections, Lambda expressions)
- Java Swing and AWT (GUI, layout managers, custom painting with Graphics2D)
- Java NIO for file handling
- `javax.swing.Timer` for the countdown

## How to Run

1. Install JDK 8 or above.
2. Download or clone this repository.
3. Open a terminal in the project folder and run:

```
javac QuizSystem.java
java QuizSystem
```

`users.txt` and `results.txt` are created automatically on the first run.

## Default Admin Login (demo only)

| Username | Password |
|----------|----------|
| admin    | admin123 |

Students can create an account using the **Register** button on the login page.

## Project Structure

```
java-swing-quiz-app
 |-- QuizSystem.java   (complete application)
 |-- 01-login.png.png
 |-- 02-qustions.png.png
 |-- 03-admin.png.png
 |-- README.md
```

## Future Improvements

- Store users and results in a MySQL database using JDBC
- Hash passwords instead of saving plain text
- Load questions from a file or database
- Add question categories and difficulty levels

## Author

**Parandhaman I**
MCA, Thirumalai Engineering College, Kanchipuram
