package chatbot;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

public class Main {

    private static Db db = new Db();
    private static GeminiClient gemini = new GeminiClient();

    public static void main(String[] args) throws Exception {
        db.createTables();

        String portText = System.getenv("PORT");
        int port = (portText == null || portText.isEmpty()) ? 8080 : Integer.parseInt(portText);

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/chats", new ChatHandler());
        server.createContext("/", new StaticHandler());
        server.start();

        System.out.println("Chatbot running at http://localhost:" + port);
    }

    // ---------- helper to send a response ----------

    private static void send(HttpExchange ex, int code, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(data);
        }
    }

    private static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        send(ex, code, "application/json; charset=UTF-8", json.getBytes("UTF-8"));
    }

    private static void sendError(HttpExchange ex, int code, String message) throws IOException {
        sendJson(ex, code, "{\"error\":\"" + Json.escape(message) + "\"}");
    }

    // ---------- /api/chats ----------

    static class ChatHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod();
            String rest = ex.getRequestURI().getPath().substring("/api/chats".length());

            try {
                // /api/chats
                if (rest.isEmpty() || rest.equals("/")) {
                    if (method.equals("GET")) {
                        listChats(ex);
                    } else if (method.equals("POST")) {
                        newChat(ex);
                    } else {
                        sendError(ex, 405, "Method not allowed");
                    }
                    return;
                }

                // /api/chats/{id}  or  /api/chats/{id}/message
                String[] parts = rest.substring(1).split("/");
                int chatId = Integer.parseInt(parts[0]);

                if (parts.length == 1 && method.equals("GET")) {
                    showMessages(ex, chatId);
                } else if (parts.length == 1 && method.equals("DELETE")) {
                    db.deleteChat(chatId);
                    sendJson(ex, 200, "{\"ok\":true}");
                } else if (parts.length == 2 && parts[1].equals("message") && method.equals("POST")) {
                    sendMessage(ex, chatId);
                } else {
                    sendError(ex, 404, "Not found");
                }

            } catch (NumberFormatException e) {
                sendError(ex, 400, "Invalid chat id");
            } catch (Exception e) {
                e.printStackTrace();
                sendError(ex, 500, e.getMessage());
            }
        }

        private void listChats(HttpExchange ex) throws Exception {
            List<String[]> chats = db.getChats();
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < chats.size(); i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append("{\"id\":").append(chats.get(i)[0]);
                sb.append(",\"title\":\"").append(Json.escape(chats.get(i)[1])).append("\"}");
            }
            sb.append("]");
            sendJson(ex, 200, sb.toString());
        }

        private void newChat(HttpExchange ex) throws Exception {
            int id = db.createChat("New chat");
            sendJson(ex, 200, "{\"id\":" + id + "}");
        }

        private void showMessages(HttpExchange ex, int chatId) throws Exception {
            List<String[]> messages = db.getMessages(chatId);
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < messages.size(); i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append("{\"role\":\"").append(messages.get(i)[0]).append("\"");
                sb.append(",\"content\":\"").append(Json.escape(messages.get(i)[1])).append("\"}");
            }
            sb.append("]");
            sendJson(ex, 200, sb.toString());
        }

        private void sendMessage(HttpExchange ex, int chatId) throws Exception {
            String body = Json.readAll(ex.getRequestBody());
            List<String> found = Json.getStrings(body, "message");
            if (found.isEmpty() || found.get(0).trim().isEmpty()) {
                sendError(ex, 400, "Message is empty");
                return;
            }
            String question = found.get(0).trim();

            // old messages of this chat go to Gemini so it remembers the conversation
            List<String[]> history = db.getMessages(chatId);
            boolean firstMessage = history.isEmpty();

            db.saveMessage(chatId, "user", question);
            if (firstMessage) {
                String title = question.length() > 30 ? question.substring(0, 30) + "..." : question;
                db.updateTitle(chatId, title);
            }

            history.add(new String[]{"user", question});
            String reply = gemini.ask(history);

            db.saveMessage(chatId, "model", reply);
            sendJson(ex, 200, "{\"reply\":\"" + Json.escape(reply) + "\"}");
        }
    }

    // ---------- serves index.html, style.css, script.js ----------

    static class StaticHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange ex) throws IOException {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            if (path.contains("..")) {
                send(ex, 400, "text/plain", "Bad request".getBytes("UTF-8"));
                return;
            }

            InputStream in = Main.class.getResourceAsStream("/static" + path);
            if (in == null) {
                send(ex, 404, "text/plain", "Not found".getBytes("UTF-8"));
                return;
            }

            String type = "text/plain";
            if (path.endsWith(".html")) {
                type = "text/html; charset=UTF-8";
            } else if (path.endsWith(".css")) {
                type = "text/css; charset=UTF-8";
            } else if (path.endsWith(".js")) {
                type = "application/javascript; charset=UTF-8";
            }

            byte[] data = Json.readAll(in).getBytes("UTF-8");
            in.close();
            send(ex, 200, type, data);
        }
    }
}
