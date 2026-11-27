package chatbot;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

// Small helper for the little bit of JSON we need (no external library).
public class Json {

    // Makes a normal string safe to put inside a JSON string
    public static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    // Finds every  "key": "value"  in the json text and returns the values
    public static List<String> getStrings(String json, String key) {
        List<String> result = new ArrayList<>();
        String find = "\"" + key + "\"";
        int pos = 0;
        int len = json.length();

        while (pos < len) {
            int at = json.indexOf(find, pos);
            if (at == -1) {
                break;
            }
            int i = at + find.length();
            while (i < len && Character.isWhitespace(json.charAt(i))) {
                i++;
            }
            if (i >= len || json.charAt(i) != ':') {
                pos = at + find.length();
                continue;
            }
            i++;
            while (i < len && Character.isWhitespace(json.charAt(i))) {
                i++;
            }
            if (i >= len || json.charAt(i) != '"') {
                pos = i;
                continue;
            }
            i++; // skip the opening quote

            StringBuilder sb = new StringBuilder();
            while (i < len) {
                char c = json.charAt(i);
                if (c == '"') {
                    break;
                }
                if (c == '\\' && i + 1 < len) {
                    char next = json.charAt(i + 1);
                    i += 2;
                    switch (next) {
                        case 'n':
                            sb.append('\n');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'u':
                            if (i + 4 <= len) {
                                sb.append((char) Integer.parseInt(json.substring(i, i + 4), 16));
                                i += 4;
                            }
                            break;
                        default:
                            sb.append(next); // handles \" \\ and \/
                    }
                } else {
                    sb.append(c);
                    i++;
                }
            }
            result.add(sb.toString());
            pos = i + 1;
        }
        return result;
    }

    // Reads a whole stream into a UTF-8 string
    public static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = in.read(buffer)) != -1) {
            out.write(buffer, 0, n);
        }
        return new String(out.toByteArray(), "UTF-8");
    }
}
