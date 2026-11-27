-- Optional: the app creates these tables by itself on startup.
-- Run this only if you want to create them by hand.

CREATE DATABASE IF NOT EXISTS chatbot_db CHARACTER SET utf8mb4;
USE chatbot_db;

CREATE TABLE IF NOT EXISTS chats (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) CHARACTER SET utf8mb4;

CREATE TABLE IF NOT EXISTS messages (
    id INT AUTO_INCREMENT PRIMARY KEY,
    chat_id INT NOT NULL,
    role VARCHAR(10) NOT NULL,        -- 'user' or 'model'
    content TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (chat_id) REFERENCES chats(id) ON DELETE CASCADE
) CHARACTER SET utf8mb4;
