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

    // ✅ Handles commands with output redirection, e.g. "echo hi > file.txt" or "ls
    // > file.txt"
    private static void handleRedirection(String inputLine) throws IOException, InterruptedException {
        String[] parts = inputLine.split(">");
        if (parts.length < 2)
            return;

        String left = parts[0].trim();
        String right = parts[1].trim();

        // remove optional "1" (like 1> or " 1>") before filename
        if (right.startsWith("1"))
            right = right.substring(1).trim();

        File outFile = new File(right);
        List<String> leftTokens = tokenize(left);
        if (leftTokens.isEmpty())
            return;

        // handle builtin echo separately
        if (leftTokens.get(0).equals("echo")) {
            String message = reconstructEchoMessage(leftTokens);
            try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile))) {
                pw.println(message);
            }
            return;
        }

        // ✅ External command redirection
        ProcessBuilder pb = new ProcessBuilder(leftTokens);
        pb.redirectOutput(outFile);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT); // errors still go to console
        Process process = pb.start();
        process.waitFor();
    }

    private static void runExternal(List<String> tokens) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.inheritIO(); // show program output directly in shell
        Process process = pb.start();
        process.waitFor();
    }

    private static void handleEcho(List<String> tokens) {
        String message = reconstructEchoMessage(tokens);
        System.out.println(message);
    }

    // ✅ Handles single/double quotes in arguments
    private static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false, inDouble = false;

        for (char c : input.toCharArray()) {
            if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
                continue;
            }
            if (c == '"' && !inSingle) {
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
        // strip matching quotes
        if ((message.startsWith("'") && message.endsWith("'")) ||
                (message.startsWith("\"") && message.endsWith("\""))) {
            message = message.substring(1, message.length() - 1);
        }

        return message;
    }
}
