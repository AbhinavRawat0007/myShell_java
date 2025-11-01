import java.io.*;
import java.util.*;

public class Main {

    private static File currentDirectory = new File(System.getProperty("user.dir"));

    // ✅ 1. Add this helper method
    /**
     * Gets the home directory path. Prefers the HOME environment variable
     * (as used by test runners) and falls back to the Java system property.
     */
    private static String getHomeDirectory() {
        String home = System.getenv("HOME");
        if (home != null && !home.isEmpty()) {
            return home;
        }
        return System.getProperty("user.home");
    }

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

            if (cmd.equals("cd")) {
                handleCd(tokens); // Uses the updated method
                return;
            }

            if (cmd.equals("pwd")) {
                handlePwd(tokens);
                return;
            }

            if (cmd.equals("echo")) {
                handleEcho(tokens);
                return;
            }

            runExternal(tokens);

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // (Unchanged)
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
        pb.directory(currentDirectory);
        pb.redirectOutput(outFile);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process process = pb.start();
        process.waitFor();
    }

    // (Unchanged)
    private static void runExternal(List<String> tokens) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.directory(currentDirectory);
        pb.inheritIO();
        Process process = pb.start();
        process.waitFor();
    }

    // (Unchanged)
    private static void handleEcho(List<String> tokens) {
        String message = reconstructEchoMessage(tokens);
        System.out.println(message);
    }

    // (Unchanged)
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

    // (Unchanged)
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

    // ✅ 2. *** CHANGED METHOD ***
    // This method now uses getHomeDirectory()
    private static void handleCd(List<String> tokens) {
        if (tokens.size() > 2) {
            System.out.println("cd: too many arguments");
            return;
        }

        String originalPath;
        String targetPath;
        String homeDir = getHomeDirectory(); // ✅ Get home dir from helper

        if (tokens.size() == 1) {
            // Handles "cd" (no args) -> go home
            targetPath = homeDir; // ✅ Use correct home dir
            originalPath = "~";
        } else {
            targetPath = tokens.get(1);
            originalPath = targetPath;
        }

        // Handle tilde expansion
        if (targetPath.equals("~")) {
            targetPath = homeDir; // ✅ Use correct home dir
        } else if (targetPath.startsWith("~/")) {
            // Handles "cd ~/Documents"
            targetPath = homeDir + targetPath.substring(1); // ✅ Use correct home dir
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
            newDir = newDir.getCanonicalFile();

            if (!newDir.exists()) {
                System.out.println("cd: " + originalPath + ": No such file or directory");
            } else if (!newDir.isDirectory()) {
                System.out.println("cd: " + originalPath + ": Not a directory");
            } else {
                currentDirectory = newDir;
            }
        } catch (IOException e) {
            System.out.println("cd: " + originalPath + ": Error resolving path");
        }
    }

    // (Unchanged)
    private static void handlePwd(List<String> tokens) {
        if (tokens.size() > 1) {
            System.out.println("pwd: too many arguments");
            return;
        }
        try {
            System.out.println(currentDirectory.getCanonicalPath());
        } catch (IOException e) {
            System.out.println("pwd: error resolving current path: " + e.getMessage());
        }
    }
}