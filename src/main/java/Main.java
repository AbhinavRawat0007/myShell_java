import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Main {

    enum ShellType {
        TYPE, ECHO, EXIT, PWD, CD, CAT, HISTORY, NONE
    }

    private static final Map<String, ShellType> builtins = Map.of(
            "type", ShellType.TYPE,
            "echo", ShellType.ECHO,
            "exit", ShellType.EXIT,
            "pwd", ShellType.PWD,
            "cd", ShellType.CD,
            "history", ShellType.HISTORY);

    private static final Map<String, ShellType> externals = Map.of("cat", ShellType.CAT);

    // REMOVED: private static final String PATH = System.getenv("PATH");
    // REMOVED: private static final String[] DIRECTORIES = PATH != null ?
    // PATH.split(File.pathSeparator) : new String[0];

    private static File currentDir = new File(System.getProperty("user.dir"));
    private static final List<String> commandHistory = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        StringBuilder lineBuffer = new StringBuilder();
        boolean exit = false;

        // We can't use Scanner.nextLine() for tab-completion.
        // We must read character by character.

        while (!exit) {
            System.out.print("$ ");
            lineBuffer.setLength(0); // Clear buffer for new command

            while (true) {
                int c = System.in.read();

                if (c == -1) { // End of stream
                    exit = true;
                    break;
                }

                char ch = (char) c;

                if (ch == '\n') { // Enter key
                    // System.out.println(); // <-- Kept commented out for non-interactive tests
                    String input = lineBuffer.toString().trim();
                    if (input.isEmpty()) {
                        break; // Empty line, show new prompt
                    }

                    // Add command to history
                    commandHistory.add(input);

                    // --- Start of original processing logic ---
                    if (input.contains(" | ")) {
                        executePipeline(input);
                    } else {
                        List<String> parts = parseInput(input);
                        if (parts.isEmpty()) {
                            break;
                        }

                        String command = parts.get(0);
                        String[] arguments = parts.subList(1, parts.size()).toArray(new String[0]);

                        if (externals.containsKey(command)) {
                            switch (externals.getOrDefault(command, ShellType.NONE)) {
                                case CAT -> cat(arguments);
                                default -> nullCommand(parts);
                            }
                        } else {
                            switch (builtins.getOrDefault(command, ShellType.NONE)) {
                                case EXIT -> exit = true;
                                case ECHO -> echo(arguments);
                                case TYPE -> type(arguments);
                                case PWD -> pwd();
                                case CD -> cd(arguments);
                                case HISTORY -> history();
                                default -> nullCommand(parts);
                            }
                        }
                    }
                    // --- End of original processing logic ---

                    break; // Command processed, break to show new prompt

                } else if (ch == '\t') { // Tab key
                    // --- AUTO-COMPLETION LOGIC ---
                    String currentInput = lineBuffer.toString();

                    String completed = handleAutoComplete(currentInput);

                    // Redraw the line: \r (carriage return) + prompt + completed line
                    System.out.print("\r$ " + completed);

                    // Update the buffer to match
                    lineBuffer.setLength(0);
                    lineBuffer.append(completed);

                } else if (c == 127) { // Backspace (ASCII)
                    if (lineBuffer.length() > 0) {
                        lineBuffer.deleteCharAt(lineBuffer.length() - 1);
                        // Erase character on screen: Backspace, Space, Backspace
                        System.out.print("\b \b");
                    }
                } else { // Regular character
                    lineBuffer.append(ch);
                    // System.out.print(ch); // <-- Kept commented out for non-interactive tests
                }
            } // end inner loop
        } // end outer loop
    }

    /**
     * Handles tab-completion logic.
     * 
     * @param currentInput The text currently typed by the user.
     * @return The auto-completed string (based on LCP).
     */
    private static String handleAutoComplete(String currentInput) {
        if (currentInput.isEmpty()) {
            return currentInput;
        }

        // We only autocomplete the *first word* for this challenge.
        // A real shell would parse tokens.
        if (currentInput.contains(" ")) {
            return currentInput;
        }

        List<String> matches = new ArrayList<>();

        // 1. Check built-ins
        for (String builtin : builtins.keySet()) {
            if (builtin.startsWith(currentInput)) {
                matches.add(builtin);
            }
        }

        // 2. Check 'externals' (like cat)
        for (String external : externals.keySet()) {
            if (external.startsWith(currentInput)) {
                matches.add(external);
            }
        }

        // 3. Check executables in PATH
        // *** MODIFICATION: Get PATH here, not as static final ***
        String path = System.getenv("PATH");
        String[] directories = path != null ? path.split(File.pathSeparator) : new String[0];

        for (String dir : directories) {
            File d = new File(dir);
            if (!d.isDirectory())
                continue;

            // *** THIS IS THE FIX: Use FileFilter (f -> ...) ***
            File[] files = d.listFiles(f -> f.getName().startsWith(currentInput));

            if (files != null) {
                for (File file : files) {
                    matches.add(file.getName());
                }
            }
        }

        if (matches.isEmpty()) {
            return currentInput; // No completion
        }

        // 4. Find Longest Common Prefix (LCP)
        String lCP = findLCP(matches);

        // If LCP is empty (e.g., "apple" and "banana"), return original input
        return lCP.isEmpty() ? currentInput : lCP;
    }

    /**
     * Finds the Longest Common Prefix (LCP) among a list of strings.
     * 
     * @param strings The list of strings to search.
     * @return The LCP.
     */
    private static String findLCP(List<String> strings) {
        if (strings.isEmpty()) {
            return "";
        }

        String first = strings.get(0);
        for (int i = 0; i < first.length(); i++) {
            char c = first.charAt(i);
            for (int j = 1; j < strings.size(); j++) {
                if (i >= strings.get(j).length() || strings.get(j).charAt(i) != c) {
                    // Mismatch found
                    return first.substring(0, i);
                }
            }
        }
        // All strings are identical (or only one string)
        return first;
    }

    private static void executePipeline(String input) throws IOException, InterruptedException {
        // Split by pipe operator
        String[] commands = input.split("\\s*\\|\\s*");

        List<List<String>> parsedCommands = new ArrayList<>();
        for (String cmd : commands) {
            List<String> parsed = parseInput(cmd.trim());
            if (!parsed.isEmpty()) {
                parsedCommands.add(parsed);
            }
        }

        if (parsedCommands.size() < 2) {
            System.out.println("Pipeline requires at least 2 commands");
            return;
        }

        // Build pipeline with mixed built-ins and external commands
        executeMixedPipeline(parsedCommands);
    }

    private static void executeMixedPipeline(List<List<String>> commands) throws IOException, InterruptedException {
        PipedOutputStream[] pipeOuts = new PipedOutputStream[commands.size() - 1];
        PipedInputStream[] pipeIns = new PipedInputStream[commands.size() - 1];

        // Create pipes between commands
        for (int i = 0; i < commands.size() - 1; i++) {
            pipeOuts[i] = new PipedOutputStream();
            pipeIns[i] = new PipedInputStream(pipeOuts[i], 65536);
        }

        List<Thread> threads = new ArrayList<>();
        List<Process> processes = new ArrayList<>();

        for (int i = 0; i < commands.size(); i++) {
            List<String> cmd = commands.get(i);
            String cmdName = cmd.get(0);
            String[] args = cmd.subList(1, cmd.size()).toArray(new String[0]);

            InputStream cmdInput;
            OutputStream cmdOutput;

            // Set input stream
            if (i == 0) {
                cmdInput = System.in;
            } else {
                cmdInput = pipeIns[i - 1];
            }

            // Set output stream
            if (i == commands.size() - 1) {
                cmdOutput = System.out;
            } else {
                cmdOutput = pipeOuts[i];
            }

            // Check if it's a built-in command
            if (builtins.containsKey(cmdName)) {
                final InputStream finalInput = cmdInput;
                final OutputStream finalOutput = cmdOutput;
                final int index = i;

                Thread builtinThread = new Thread(() -> {
                    try {
                        executeBuiltinInPipeline(cmdName, args, finalInput, finalOutput);
                    } catch (IOException e) {
                        e.printStackTrace();
                    } finally {
                        // Close output stream if it's a pipe (not stdout)
                        if (index < commands.size() - 1) {
                            closeQuietly(finalOutput);
                        }
                    }
                });
                builtinThread.start();
                threads.add(builtinThread);
            } else {
                // External command
                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.directory(currentDir);

                Process process = pb.start();
                processes.add(process);

                // Connect input
                if (i > 0) {
                    final InputStream in = cmdInput;
                    final OutputStream out = process.getOutputStream();
                    Thread inputThread = new Thread(() -> {
                        pipeData(in, out, true);
                    });
                    inputThread.start();
                    threads.add(inputThread);
                } else {
                    closeQuietly(process.getOutputStream());
                }

                // Connect output
                if (i < commands.size() - 1) {
                    final InputStream in = process.getInputStream();
                    final OutputStream out = cmdOutput;
                    Thread outputThread = new Thread(() -> {
                        pipeData(in, out, true);
                    });
                    outputThread.start();
                    threads.add(outputThread);
                } else {
                    Thread outputThread = new Thread(() -> {
                        pipeData(process.getInputStream(), System.out, false);
                    });
                    outputThread.start();
                    threads.add(outputThread);
                }

                // Always pipe stderr to System.err
                Thread errorThread = new Thread(() -> {
                    pipeData(process.getErrorStream(), System.err, false);
                });
                errorThread.start();
                threads.add(errorThread);
            }
        }

        // Wait for all threads to complete
        for (Thread t : threads) {
            t.join();
        }

        // Wait for all processes to complete
        for (Process p : processes) {
            p.waitFor();
        }
    }

    private static void executeBuiltinInPipeline(String cmdName, String[] args,
            InputStream input, OutputStream output) throws IOException {
        PrintStream out = new PrintStream(output, true);
        BufferedReader reader = new BufferedReader(new InputStreamReader(input));

        switch (builtins.get(cmdName)) {
            case ECHO -> {
                if (args.length > 0) {
                    out.println(String.join(" ", args));
                } else {
                    out.println();
                }
            }
            case TYPE -> {
                // Read and discard input from pipeline
                while (reader.ready() && reader.readLine() != null) {
                    // Consume input but don't use it
                }

                if (args.length >= 1) {
                    String cmdToCheck = args[0];
                    if (builtins.containsKey(cmdToCheck)) {
                        out.println(cmdToCheck + " is a shell builtin");
                    } else {
                        boolean found = false;

                        // *** MODIFICATION: Get PATH here, not as static final ***
                        String path = System.getenv("PATH");
                        String[] directories = path != null ? path.split(File.pathSeparator) : new String[0];

                        for (String dir : directories) {
                            File file = new File(dir, cmdToCheck);
                            if (file.exists() && file.canExecute()) {
                                out.println(cmdToCheck + " is " + file.getAbsolutePath());
                                found = true;
                                break;
                            }
                        }
                        if (!found) {
                            out.println(cmdToCheck + ": not found");
                        }
                    }
                }
            }
            case PWD -> {
                out.println(currentDir.getAbsolutePath());
            }
            case HISTORY -> {
                for (int i = 0; i < commandHistory.size(); i++) {
                    out.printf("%5d  %s%n", i + 1, commandHistory.get(i));
                }
            }
            case CAT -> {
                // If no args, read from stdin
                if (args.length == 0) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        out.println(line);
                    }
                } else {
                    for (String file : args) {
                        try {
                            Path filePath = Paths.get(file);
                            String content = Files.readString(filePath);
                            out.print(content);
                        } catch (IOException e) {
                            System.err.println("cat: " + file + ": No such file or directory");
                        }
                    }
                }
            }
            default -> {
                // Other built-ins that don't make sense in pipelines
            }
        }

        out.flush();
    }

    private static void pipeData(InputStream in, OutputStream out, boolean closeOut) {
        byte[] buffer = new byte[8192];
        try {
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
                out.flush();
            }
        } catch (IOException e) {
            // Stream closed or error
        } finally {
            closeQuietly(in);
            if (closeOut) {
                closeQuietly(out);
            }
        }
    }

    private static void closeQuietly(Closeable c) {
        try {
            if (c != null) {
                c.close();
            }
        } catch (IOException ignored) {
        }
    }

    private static List<String> parseInput(String input) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false;
        boolean inDouble = false;
        boolean escape = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (escape) {
                if (inSingle) {
                    current.append('\\').append(c);
                } else if (inDouble) {
                    switch (c) {
                        case '$', '`', '"', '\\', '\n' -> current.append(c);
                        default -> current.append('\\').append(c);
                    }
                } else {
                    current.append(c);
                }
                escape = false;
                continue;
            }

            if (c == '\\') {
                escape = true;
                continue;
            }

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
                    result.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            current.append(c);
        }

        if (escape) {
            current.append('\\');
        }

        if (current.length() > 0) {
            result.add(current.toString());
        }

        return result;
    }

    private static String typeText(String command) {
        return command + " is a shell builtin";
    }

    private static String notFoundText(String command) {
        return command + ": not found";
    }

    private static String commandNotFoundText(String command) {
        return command + ": command not found";
    }

    private static void type(String[] command) {
        if (command.length >= 1) {
            String cmdToCheck = command[0];
            if (builtins.containsKey(cmdToCheck)) {
                System.out.println(typeText(cmdToCheck));
            } else {
                boolean found = false;

                // *** MODIFICATION: Get PATH here, not as static final ***
                String path = System.getenv("PATH");
                String[] directories = path != null ? path.split(File.pathSeparator) : new String[0];

                for (String dir : directories) {
                    File file = new File(dir, cmdToCheck);
                    if (file.exists() && file.canExecute()) {
                        System.out.println(cmdToCheck + " is " + file.getAbsolutePath());
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    System.out.println(notFoundText(cmdToCheck));
                }
            }
        } else {
            System.out.println("type: missing argument");
        }
    }

    private static void nullCommand(List<String> parts) throws IOException {
        String command = parts.get(0);

        // *** MODIFICATION: Get PATH here, not as static final ***
        String path = System.getenv("PATH");
        String[] directories = path != null ? path.split(File.pathSeparator) : new String[0];

        for (String dir : directories) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) {
                ProcessBuilder pb = new ProcessBuilder(parts);
                pb.directory(currentDir);
                pb.inheritIO();
                try {
                    Process program = pb.start();
                    program.waitFor();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return;
            }
        }
        System.out.println(commandNotFoundText(command));
    }

    private static void pwd() {
        System.out.println(currentDir.getAbsolutePath());
    }

    private static void cd(String[] command) {
        if (command.length >= 1) {
            String target = command[0];
            File targetDir;

            if (target.equals("~")) {
                String home = System.getenv("HOME");
                targetDir = (home != null) ? new File(home) : new File(System.getProperty("user.home"));
            } else if (new File(target).isAbsolute()) {
                targetDir = new File(target);
            } else {
                targetDir = new File(currentDir, target);
            }

            try {
                Path normalizedPath = targetDir.toPath().toRealPath();
                targetDir = normalizedPath.toFile();
            } catch (IOException e) {
                // If we can't normalize (path doesn't exist), use the original
            }

            if (targetDir.exists() && targetDir.isDirectory()) {
                currentDir = targetDir;
                System.setProperty("user.dir", currentDir.getAbsolutePath());
            } else {
                System.out.println("cd: " + target + ": No such file or directory");
            }
        } else {
            System.out.println("cd: missing argument");
        }
    }

    private static void echo(String[] output) {
        if (output.length > 0) {
            System.out.println(String.join(" ", output));
        } else {
            System.out.println();
        }
    }

    private static void cat(String[] files) {
        for (String file : files) {
            try {
                Path filePath = Paths.get(file);
                String content = Files.readString(filePath);
                System.out.print(content);
            } catch (IOException e) {
                System.out.println("cat: " + file + ": No such file or directory");
            }
        }
    }

    private static void history() {
        for (int i = 0; i < commandHistory.size(); i++) {
            System.out.printf("%5d  %s%n", i + 1, commandHistory.get(i));
        }
    }
}