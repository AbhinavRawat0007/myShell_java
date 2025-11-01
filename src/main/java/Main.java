import java.io.*;
import java.util.*;

public class Main {

    // ✅ 1. Add this field to track the current working directory
    private static File currentDirectory = new File(System.getProperty("user.dir"));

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

            // ✅ 2. Add this check for the 'cd' builtin
            if (cmd.equals("cd")) {
                handleCd(tokens);
                return;
            }

            if (cmd.equals("echo")) {
                handleEcho(tokens);
                return;
            }

            runExternal(tokens);

        } catch (Exception e) {
            // The error you saw came from here
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ✅ 4. Update handleRedirection
    private static void handleRedirection(String inputLine) throws IOException, InterruptedException {
        String[] parts = inputLine.split(">");
        if (parts.length < 2)
            return;

        String left = parts[0].trim();
        String right = parts[1].trim();

        if (right.startsWith("1")) {
            right = right.substring(1).trim();
        }

        File outFile = new File(right);
        List<String> leftTokens = tokenize(left);
        if (leftTokens.isEmpty())
            return;

        if (leftTokens.size() > 1 && leftTokens.get(leftTokens.size() - 1).equals("1")) {
            leftTokens.remove(leftTokens.size() - 1);
        }

        if (leftTokens.get(0).equals("echo")) {
            String message = reconstructEchoMessage(leftTokens);
            try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile))) {
                pw.println(message);
            }
            return;
        }

        ProcessBuilder pb = new ProcessBuilder(leftTokens);
        pb.directory(currentDirectory); // ✅ Set working directory for new process
        pb.redirectOutput(outFile);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process process = pb.start();
        process.waitFor();
    }

    // ✅ 4. Update runExternal
    private static void runExternal(List<String> tokens) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.directory(currentDirectory); // ✅ Set working directory for new process
        pb.inheritIO();
        Process process = pb.start();
        process.waitFor();
    }

    private static void handleEcho(List<String> tokens) {
        String message = reconstructEchoMessage(tokens);
        System.out.println(message);
    }

    // (Tokenizer is unchanged)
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
                if (i + 1 < input.length()) {
                    char next = input.charAt(i + 1);

                    if (inSingle) {
                        current.append('\\');
                    } else if (inDouble) {
                        switch (next) {
                            case '\\':
                            case '"':
                            case '$':
                            case '`':
                                current.append(next);
                                i++;
                                continue;
                            default:
                                current.append('\\');
                        }
                    } else {
                        if (next == '\'' || next == '"' || next == ' ' || next == '\\') {
                            current.append(next);
                            i++;
                            continue;
                        } else {
                            current.append(next);
                            i++;
                            continue;
                        }
                    }
                } else {
                    current.append('\\');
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

    // (reconstructEchoMessage is unchanged)
    private static String reconstructEchoMessage(List<String> tokens) {
        if (tokens.size() <= 1)
            return "";

        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < tokens.size(); i++) {
            sb.append(tokens.get(i));
            if (i < tokens.size() - 1)
                sb.append(" ");
        }

        return sb.toString();
    }

    // ✅ 3. Add this new method to handle the 'cd' command
    private static void handleCd(List<String> tokens) {
        if (tokens.size() > 2) {
            System.out.println("cd: too many arguments");
            return;
        }

        String targetPath;
        if (tokens.size() == 1) {
            // This handles "cd" with no arguments (Stage #GP4)
            targetPath = System.getProperty("user.home");
        } else {
            // This handles "cd /path/to/dir"
            targetPath = tokens.get(1);
        }

        File newDir;
        if (targetPath.startsWith("/")) {
            // Absolute path
            newDir = new File(targetPath);
        } else {
            // Relative path
            newDir = new File(currentDirectory, targetPath);
        }

        try {
            // Use getCanonicalFile to resolve ".." and "." paths correctly
            newDir = newDir.getCanonicalFile();

            if (!newDir.exists()) {
                System.out.println("cd: " + targetPath + ": No such file or directory");
            } else if (!newDir.isDirectory()) {
                System.out.println("cd: " + targetPath + ": Not a directory");
            } else {
                // Success: Update the shell's current directory state
                currentDirectory = newDir;
            }
        } catch (IOException e) {
            System.out.println("cd: " + targetPath + ": Error resolving path");
        }
    }
}