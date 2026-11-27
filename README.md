# AI Chatbot

A chatbot built with **Java, JDBC, MySQL, Gemini API, HTML, CSS and JavaScript**.

## Features
- Ask anything and get answers from the Gemini API
- Chat history is saved in MySQL (using JDBC) and can be opened again later
- Gemini gets the old messages of the chat, so it remembers the conversation
- Create new chats and delete old ones
- Responsive UI (works on mobile too)

## Project structure
```
src/main/java/chatbot/
    Main.java          - HTTP server + API routes
    Db.java            - JDBC code for MySQL
    GeminiClient.java  - calls the Gemini API
    Json.java          - tiny JSON helper
src/main/resources/static/
    index.html, style.css, script.js   - frontend
schema.sql             - tables (optional, app creates them itself)
```

## How to run

1. Install Java 8+, Maven and MySQL.
2. Get a free Gemini API key from https://aistudio.google.com/apikey
3. Set the environment variables:

   | Variable         | Meaning                          | Default                    |
   |------------------|----------------------------------|----------------------------|
   | `GEMINI_API_KEY` | your Gemini key (required)       | -                          |
   | `DB_URL`         | JDBC url                         | `jdbc:mysql://localhost:3306/chatbot_db?...` |
   | `DB_USER`        | MySQL user                       | `root`                     |
   | `DB_PASSWORD`    | MySQL password                   | empty                      |
   | `GEMINI_MODEL`   | model name                       | `gemini-2.5-flash`         |
   | `PORT`           | server port                      | `8080`                     |

   Windows (cmd):
   ```
   set GEMINI_API_KEY=your_key_here
   set DB_PASSWORD=your_mysql_password
   ```
   Linux / Mac:
   ```
   export GEMINI_API_KEY=your_key_here
   export DB_PASSWORD=your_mysql_password
   ```

4. Build and run:
   ```
   mvn package
   java -jar target/chatbot.jar
   ```
5. Open http://localhost:8080

The database and tables are created automatically on the first start.

## Deploy on Render
Push the project to GitHub, create a new **Web Service** on Render with
"Docker" as the environment (the `Dockerfile` is included), and add the
environment variables above. Use a hosted MySQL database for `DB_URL`.

## API
| Method | URL                          | What it does              |
|--------|------------------------------|---------------------------|
| GET    | `/api/chats`                 | list all chats            |
| POST   | `/api/chats`                 | create a new chat         |
| GET    | `/api/chats/{id}`            | get messages of a chat    |
| POST   | `/api/chats/{id}/message`    | send message, get reply   |
| DELETE | `/api/chats/{id}`            | delete a chat             |
