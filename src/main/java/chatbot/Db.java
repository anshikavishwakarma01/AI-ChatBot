package chatbot;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// All the JDBC + MySQL work for storing chats and messages.
public class Db {

    private String url;
    private String user;
    private String password;

    public Db() {
        url = getEnv("DB_URL", "jdbc:mysql://localhost:3306/chatbot_db"
                + "?createDatabaseIfNotExist=true&useSSL=false"
                + "&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        user = getEnv("DB_USER", "root");
        password = getEnv("DB_PASSWORD", "");
    }

    private static String getEnv(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        return value;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    // Creates the tables if they are not there yet
    public void createTables() throws SQLException {
        String chatsTable = "CREATE TABLE IF NOT EXISTS chats ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "title VARCHAR(100) NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                + ") CHARACTER SET utf8mb4";

        String messagesTable = "CREATE TABLE IF NOT EXISTS messages ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "chat_id INT NOT NULL, "
                + "role VARCHAR(10) NOT NULL, "
                + "content TEXT NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY (chat_id) REFERENCES chats(id) ON DELETE CASCADE"
                + ") CHARACTER SET utf8mb4";

        try (Connection con = getConnection(); Statement st = con.createStatement()) {
            st.executeUpdate(chatsTable);
            st.executeUpdate(messagesTable);
        }
    }

    // Makes a new empty chat and returns its id
    public int createChat(String title) throws SQLException {
        String sql = "INSERT INTO chats (title) VALUES (?)";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Could not create chat");
    }

    // Returns all chats (newest first) as {id, title}
    public List<String[]> getChats() throws SQLException {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT id, title FROM chats ORDER BY id DESC";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new String[]{String.valueOf(rs.getInt("id")), rs.getString("title")});
            }
        }
        return list;
    }

    // Returns all messages of one chat (oldest first) as {role, content}
    public List<String[]> getMessages(int chatId) throws SQLException {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT role, content FROM messages WHERE chat_id = ? ORDER BY id ASC";
        try (Connection con = getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, chatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new String[]{rs.getString("role"), rs.getString("content")});
                }
            }
        }
        return list;
    }

    public void saveMessage(int chatId, String role, String content) throws SQLException {
        String sql = "INSERT INTO messages (chat_id, role, content) VALUES (?, ?, ?)";
        try (Connection con = getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, chatId);
            ps.setString(2, role);
            ps.setString(3, content);
            ps.executeUpdate();
        }
    }

    public void updateTitle(int chatId, String title) throws SQLException {
        String sql = "UPDATE chats SET title = ? WHERE id = ?";
        try (Connection con = getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setInt(2, chatId);
            ps.executeUpdate();
        }
    }

    // Messages are removed automatically because of ON DELETE CASCADE
    public void deleteChat(int chatId) throws SQLException {
        String sql = "DELETE FROM chats WHERE id = ?";
        try (Connection con = getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, chatId);
            ps.executeUpdate();
        }
    }
}
