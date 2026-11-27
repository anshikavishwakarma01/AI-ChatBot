package chatbot;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

// Talks to the Gemini API using plain HttpURLConnection.
public class GeminiClient {

    private String apiKey;
    private String model;

    public GeminiClient() {
        apiKey = System.getenv("GEMINI_API_KEY");
        model = System.getenv("GEMINI_MODEL");
        if (model == null || model.isEmpty()) {
            model = "gemini-2.5-flash";
        }
    }

    // history = list of {role, text}, role is "user" or "model". Last one is the new question.
    public String ask(List<String[]> history) throws IOException {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IOException("GEMINI_API_KEY is not set");
        }

        StringBuilder body = new StringBuilder();
        body.append("{\"contents\":[");
        for (int i = 0; i < history.size(); i++) {
            String[] item = history.get(i);
            if (i > 0) {
                body.append(",");
            }
            body.append("{\"role\":\"").append(item[0]).append("\",");
            body.append("\"parts\":[{\"text\":\"").append(Json.escape(item[1])).append("\"}]}");
        }
        body.append("]}");

        String link = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent";
        HttpURLConnection con = (HttpURLConnection) new URL(link).openConnection();
        con.setRequestMethod("POST");
        con.setRequestProperty("Content-Type", "application/json");
        con.setRequestProperty("x-goog-api-key", apiKey);
        con.setConnectTimeout(15000);
        con.setReadTimeout(120000);
        con.setDoOutput(true);

        try (OutputStream out = con.getOutputStream()) {
            out.write(body.toString().getBytes("UTF-8"));
        }

        int code = con.getResponseCode();
        InputStream stream = (code >= 400) ? con.getErrorStream() : con.getInputStream();
        String response = (stream == null) ? "" : Json.readAll(stream);

        if (code >= 400) {
            List<String> errors = Json.getStrings(response, "message");
            String why = errors.isEmpty() ? ("HTTP " + code) : errors.get(0);
            throw new IOException("Gemini error: " + why);
        }

        // The answer text is in  candidates[0].content.parts[].text
        List<String> parts = Json.getStrings(response, "text");
        if (parts.isEmpty()) {
            throw new IOException("Gemini sent an empty reply");
        }
        StringBuilder reply = new StringBuilder();
        for (String part : parts) {
            reply.append(part);
        }
        return reply.toString();
    }
}
