import java.io.*;
import java.util.*;
// --- NEW JLINE IMPORTS ---
import org.jline.reader.Completer;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.reader.EndOfFileException;
import org.jline.reader.impl.completer.StringsCompleter;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
// --- END JLINE IMPORTS ---

public class Main {

    private static File currentDirectory = new File(System.getProperty("user.dir"));

    private static final Set<String> BUILTIN_COMMANDS = Set.of(
            "echo", "exit", "pwd", "cd", "type");

    private static String getHomeDirectory() {
        String home = System.getenv("HOME");
        if (home != null && !home.isEmpty()) {
            return home;
        }
        return System.getProperty("user.home");
    }

    // (main method is unchanged)
    public static void main(String[] args) throws Exception {
        // --- JLine Setup ---
        Terminal terminal = TerminalBuilder.builder().system(true).build();

        // Create a completer. This is what provides the tab-completion.
        // We give it the list of our builtin commands.
        Completer completer = new StringsCompleter(BUILTIN_COMMANDS);

        LineReader reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .completer(completer)
                .build();
        // --- End JLine Setup ---

        // --- New JLine Main Loop ---
        while (true) {
            String inputLine = null;
            try {
                // This readLine handles tab-completion, history, etc.
                // It also shows the prompt "$ ".
                inputLine = reader.readLine("$ ");
            } catch (UserInterruptException e) {
                // User pressed Ctrl+C, just show a new prompt
                continue;
            } catch (EndOfFileException e) {
                // User pressed Ctrl+D, this means end of input.
                break; // Exit the loop
            }

            inputLine = inputLine.trim();
            if (inputLine.isEmpty()) {
                continue;
            }
            if (inputLine.equals("exit 0")) {
                break;
            }

            handleCommand(inputLine);
        }
        // --- End New JLine Main Loop ---
    }

    // (handleCommand is unchanged)
    private static void handleCommand(String inputLine) {
        try {
            if (inputLine.contains(">")) {
                handleRedirection(inputLine);
                return;
            }

            List<String> tokens = tokenize(inputLine); // Uses the updated method
            if (tokens.isEmpty())
                return;

            String cmd = tokens.get(0);

            if (cmd.equals("cd")) {
                handleCd(tokens);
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

            if (cmd.equals("type")) {
                handleType(tokens);
                return;
            }

            runExternal(tokens);

        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    // (handleRedirection is unchanged)
    private static void handleRedirection(String inputLine) throws IOException, InterruptedException {
        String operator;
        String[] parts;

        if (inputLine.contains("1>>")) {
            operator = "1>>";
            parts = inputLine.split("1>>", 2);
        } else if (inputLine.contains("2>>")) {
            operator = "2>>";
            parts = inputLine.split("2>>", 2);
        } else if (inputLine.contains(">>")) {
            operator = ">>";
            parts = inputLine.split(">>", 2);
        } else if (inputLine.contains("2>")) {
            operator = "2>";
            parts = inputLine.split("2>", 2);
        } else if (inputLine.contains("1>")) {
            operator = "1>";
            parts = inputLine.split("1>", 2);
        } else if (inputLine.contains(">")) {
            operator = ">";
            parts = inputLine.split(">", 2);
        } else {
            return;
        }

        String left = parts[0].trim();
        String right = parts[1].trim();
        File outFile = new File(right);
        List<String> leftTokens = tokenize(left);
        if (leftTokens.isEmpty()) {
            return;
        }

        String cmd = leftTokens.get(0);

        if (cmd.equals("echo")) {
            String message = reconstructEchoMessage(leftTokens);

            if (operator.equals("2>")) {
                try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile))) {
                    /* Write nothing */ }
                System.out.println(message);
            } else if (operator.equals("2>>")) {
                try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile, true))) {
                    /* Write nothing */ }
                System.out.println(message);
            } else if (operator.equals("1>>") || operator.equals(">>")) {
                try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile, true))) {
                    pw.println(message);
                }
            } else {
                try (PrintWriter pw = new PrintWriter(new FileOutputStream(outFile))) {
                    pw.println(message);
                }
            }
            return;
        }

        ProcessBuilder pb = new ProcessBuilder(leftTokens);
        pb.directory(currentDirectory);

        if (operator.equals("2>")) {
            pb.redirectError(outFile);
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        } else if (operator.equals("2>>")) {
            pb.redirectError(ProcessBuilder.Redirect.appendTo(outFile));
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        } else if (operator.equals("1>>") || operator.equals(">>")) {
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outFile));
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        } else {
            pb.redirectOutput(outFile);
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        try {
            Process process = pb.start();
            process.waitFor();
        } catch (IOException e) {
            throw new IOException(leftTokens.get(0) + ": command not found");
        }
    }

    // (runExternal is unchanged)
    private static void runExternal(List<String> tokens) throws IOException, InterruptedException {
        try {
            ProcessBuilder pb = new ProcessBuilder(tokens);
            pb.directory(currentDirectory);
            pb.inheritIO();
            Process process = pb.start();
            process.waitFor();
        } catch (IOException e) {
            throw new IOException(tokens.get(0) + ": command not found");
        }
    }

    // (handleEcho is unchanged)
    private static void handleEcho(List<String> tokens) {
        String message = reconstructEchoMessage(tokens);
        System.out.println(message);
    }

    // ✅ *** CHANGED METHOD ***
    // This method now correctly handles backslashes inside double quotes for stage
    // #QJ0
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
                                // ✅ This is the fix.
                                // It drops the backslash and appends the
                                // character that followed it (like ' or n).
                                current.append(next);
                                i++;
                                continue;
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

    // (handleCd is unchanged)
    private static void handleCd(List<String> tokens) {
        if (tokens.size() > 2) {
            System.out.println("cd: too many arguments");
            return;
        }

        String originalPath;
        String targetPath;
        String homeDir = getHomeDirectory();

        if (tokens.size() == 1) {
            targetPath = homeDir;
            originalPath = "~";
        } else {
            targetPath = tokens.get(1);
            originalPath = targetPath;
        }

        if (targetPath.equals("~")) {
            targetPath = homeDir;
        } else if (targetPath.startsWith("~/")) {
            targetPath = homeDir + targetPath.substring(1);
        }

        File newDir;
        if (targetPath.startsWith("/")) {
            newDir = new File(targetPath);
        } else {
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

    // (handlePwd is unchanged)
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

    // (handleType is unchanged)
    private static void handleType(List<String> tokens) {
        if (tokens.size() <= 1) {
            return; // 'type' with no args does nothing
        }

        String commandName = tokens.get(1);
        if (BUILTIN_COMMANDS.contains(commandName)) {
            System.out.println(commandName + " is a shell builtin");
        } else {
            String executablePath = findExecutable(commandName);
            if (executablePath != null) {
                System.out.println(commandName + " is " + executablePath);
            } else {
                System.out.println(commandName + ": not found");
            }
        }
    }

    // (findExecutable is unchanged)
    private static String findExecutable(String commandName) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isEmpty()) {
            return null;
        }

        String[] directories = pathEnv.split(":");
        for (String dir : directories) {
            File file = new File(dir, commandName);

            if (file.exists() && file.isFile() && file.canExecute()) {
                try {
                    return file.getAbsolutePath();
                } catch (SecurityException e) {
                    // Ignore
                }
            }
        }

        return null; // Not found
    }
}