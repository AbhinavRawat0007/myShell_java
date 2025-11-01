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

    private static void handleRedirection(String inputLine) throws IOException, InterruptedException {
        // Handles: echo 'Hello Maria' 1> /tmp/foo/qux.md
        String[] split = inputLine.split(">");
        if (split.length < 2)
            return;

        String left = split[0].trim();
        String right = split[1].trim();

        // Remove optional "1"
        if (right.startsWith("1"))
            right = right.substring(1).trim();

        File outFile = new File(right);

        List<String> leftTokens = tokenize(left);
        if (leftTokens.isEmpty())
            return;

        // ✅ Remove trailing "1" token before redirection (fixes cat: 1 error)
        if (leftTokens.size() > 1 && leftTokens.get(leftTokens.size() - 1).equals("1")) {
            leftTokens.remove(leftTokens.size() - 1);
        }

        String cmd = leftTokens.get(0);

        if (cmd.equals("echo")) {
            // Join message after echo
            String message = reconstructEchoMessage(leftTokens);
            try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile))) {
                pw.println(message);
            }
            return;
        }

        // Otherwise handle external command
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

    // ✅ Tokenizer that respects single/double quotes and handles backslashes inside
    // double quotes
    private static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false, inDouble = false;
        boolean escapeNext = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (escapeNext) {
                current.append(c);
                escapeNext = false;
                continue;
            }

            if (c == '\\') {
                // Only treat backslash as escape inside double quotes
                if (inDouble) {
                    escapeNext = true;
                    continue;
                }
            }

            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                continue;
            } else if (c == '"' && !inSingle) {
                inDouble = !inDouble;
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

        // Strip quotes cleanly
        if ((message.startsWith("'") && message.endsWith("'")) ||
                (message.startsWith("\"") && message.endsWith("\""))) {
            message = message.substring(1, message.length() - 1);
        }

        // ✅ Fix backslash escaping inside double quotes for echo
        message = message.replaceAll("\\\\\\\\", "\\\\"); // \\ → \
        message = message.replaceAll("\\\\\"", "\""); // \" → "
        message = message.replaceAll("\\\\'", "'"); // \' → '

        // remove stray '1' at end if caused by redirection tokens
        if (message.endsWith(" 1") || message.endsWith("1"))
            message = message.replaceAll("\\s*1$", "");

        return message;
    }
}
