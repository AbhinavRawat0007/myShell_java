import java.io.*;
import java.util.*;

public class Main {

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            System.out.flush();

            if (!scanner.hasNextLine())
                break;
            String inputLine = scanner.nextLine().trim();
            if (inputLine.isEmpty())
                continue;
            if (inputLine.equals("exit 0"))
                break;

            handleCommand(inputLine);
        }
    }

    private static void handleCommand(String inputLine) {
        try {
            if (inputLine.contains(">")) {
                handleRedirection(inputLine);
                return;
            }

            List<String> tokens = tokenize(inputLine);
            if (tokens.isEmpty())
                return;

            String cmd = tokens.get(0);
            if (cmd.equals("echo")) {
                handleEcho(tokens);
                return;
            }

            runExternal(tokens);

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ✅ Handles output redirection (both > and 1>)
    private static void handleRedirection(String inputLine) throws IOException, InterruptedException {
        String[] parts = inputLine.split(">");
        if (parts.length < 2)
            return;

        String left = parts[0].trim();
        String right = parts[1].trim();

        // Remove optional "1" prefix (like 1> file)
        if (right.startsWith("1")) {
            right = right.substring(1).trim();
        }

        File outFile = new File(right);
        List<String> leftTokens = tokenize(left);
        if (leftTokens.isEmpty())
            return;

        // ✅ Remove trailing "1" token (fix "Hello Alice 1")
        if (leftTokens.size() > 1 && leftTokens.get(leftTokens.size() - 1).equals("1")) {
            leftTokens.remove(leftTokens.size() - 1);
        }

        // handle built-in echo separately
        if (leftTokens.get(0).equals("echo")) {
            String message = reconstructEchoMessage(leftTokens);
            try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile))) {
                pw.println(message);
            }
            return;
        }

        // external command redirection
        ProcessBuilder pb = new ProcessBuilder(leftTokens);
        pb.redirectOutput(outFile);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process process = pb.start();
        process.waitFor();
    }

    private static void runExternal(List<String> tokens) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.inheritIO();
        Process process = pb.start();
        process.waitFor();
    }

    private static void handleEcho(List<String> tokens) {
        String message = reconstructEchoMessage(tokens);
        System.out.println(message);
    }

    // ✅ Tokenizer that handles quotes and backslashes properly
    private static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false, inDouble = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                continue;
            }

            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
                continue;
            }

            if (c == '\\') {
                if (inSingle) {
                    // Backslash is literal inside single quotes
                    current.append('\\');
                } else if (inDouble) {
                    // Only certain escapes are special
                    if (i + 1 < input.length()) {
                        char next = input.charAt(i + 1);
                        switch (next) {
                            case '\\':
                            case '"':
                            case '$':
                            case '`':
                                current.append(next);
                                i++; // skip next char
                                continue;
                            default:
                                // Keep backslash literally
                                current.append('\\');
                        }
                    } else {
                        current.append('\\');
                    }
                } else {
                    // Outside quotes, just take next char literally if any
                    if (i + 1 < input.length()) {
                        current.append(input.charAt(++i));
                        continue;
                    } else {
                        current.append('\\');
                    }
                }
                continue;
            }

            if (Character.isWhitespace(c) && !inSingle && !inDouble) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0)
            tokens.add(current.toString());
        return tokens;
    }

    private static String reconstructEchoMessage(List<String> tokens) {
        if (tokens.size() <= 1)
            return "";

        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < tokens.size(); i++) {
            sb.append(tokens.get(i));
            if (i < tokens.size() - 1)
                sb.append(" ");
        }

        String message = sb.toString().trim();

        // Strip matching quotes (for safety)
        if ((message.startsWith("'") && message.endsWith("'")) ||
                (message.startsWith("\"") && message.endsWith("\""))) {
            message = message.substring(1, message.length() - 1);
        }

        // ✅ Remove accidental trailing "1"
        message = message.replaceAll("\\s*1$", "").trim();

        return message;
    }
}
