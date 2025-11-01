import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.util.*;

public class Main {

    private static final Set<String> builtinCommands = new HashSet<>();
    private static File currentDir = new File(System.getProperty("user.dir"));

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        builtinCommands.addAll(Arrays.asList("exit", "echo", "type", "pwd", "cd"));
        System.out.print("$ ");

        while (sc.hasNextLine()) {
            String input = sc.nextLine().trim();
            if (input.isEmpty()) {
                System.out.print("$ ");
                continue;
            }

            List<String> partsList = parseInput(input);
            String[] parts = partsList.toArray(new String[0]);
            String command = parts[0];

            // ✅ Handle output redirection (>)
            String outputFile = null;
            List<String> cleanArgs = new ArrayList<>();
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].equals(">")) {
                    if (i + 1 < parts.length) {
                        outputFile = parts[i + 1];
                        i++; // skip filename
                    }
                } else {
                    cleanArgs.add(parts[i]);
                }
            }
            parts = cleanArgs.toArray(new String[0]);

            if (parts.length == 0) {
                System.out.print("$ ");
                continue;
            }

            command = parts[0];

            // Builtin commands
            if (builtinCommands.contains(command)) {
                switch (command) {
                    case "exit":
                        System.exit(0);
                        break;
                    case "echo":
                        handleEcho(parts, outputFile);
                        break;
                    case "pwd":
                        handleOutput(currentDir.getAbsolutePath(), outputFile);
                        break;
                    case "type":
                        handleType(parts, outputFile);
                        break;
                    case "cd":
                        handleCd(parts);
                        break;
                }
            } else {
                handleExternalCommand(parts, outputFile);
            }

            System.out.print("$ ");
        }
    }

    // Parse input respecting quotes
    public static List<String> parseInput(String input) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
                continue;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                continue;
            }

            if (!inSingleQuote && !inDoubleQuote && Character.isWhitespace(c)) {
                if (current.length() > 0) {
                    parts.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            parts.add(current.toString());
        }

        return parts;
    }

    public static void handleEcho(String[] parts, String outputFile) {
        String output = "";
        if (parts.length > 1) {
            output = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
        }
        handleOutput(output, outputFile);
    }

    public static void handleType(String[] parts, String outputFile) {
        if (parts.length < 2) {
            handleOutput("type: missing operand", outputFile);
            return;
        }

        String com = parts[1];
        if (builtinCommands.contains(com)) {
            handleOutput(com + " is a shell builtin", outputFile);
            return;
        }

        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isEmpty()) {
            handleOutput(com + ": not found", outputFile);
            return;
        }

        String[] dirs = pathEnv.split(File.pathSeparator);
        for (int i = dirs.length - 1; i >= 0; i--) {
            File file = new File(dirs[i], com);
            if (file.exists() && file.canExecute()) {
                handleOutput(com + " is " + file.getAbsolutePath(), outputFile);
                return;
            }
        }

        handleOutput(com + ": not found", outputFile);
    }

    public static void handleExternalCommand(String[] parts, String outputFile) {
        String command = parts[0];
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isEmpty()) {
            handleOutput(command + ": command not found", outputFile);
            return;
        }

        for (String dir : pathEnv.split(File.pathSeparator)) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) {
                try {
                    ProcessBuilder pb = new ProcessBuilder(parts);
                    pb.directory(currentDir);
                    if (outputFile != null) {
                        pb.redirectOutput(new File(outputFile));
                    } else {
                        pb.inheritIO();
                    }
                    Process p = pb.start();
                    p.waitFor();
                    return;
                } catch (IOException | InterruptedException e) {
                    handleOutput("Error running command: " + e.getMessage(), outputFile);
                    return;
                }
            }
        }
        handleOutput(command + ": command not found", outputFile);
    }

    public static void handleCd(String[] parts) {
        if (parts.length < 2)
            return;

        String target = parts[1];

        if (target.equals("~")) {
            String home = System.getenv("HOME");
            if (home == null || home.isEmpty()) {
                System.out.println("cd: HOME not set");
                return;
            }
            currentDir = new File(home);
            return;
        }

        File newDir = new File(target);
        if (!newDir.isAbsolute())
            newDir = new File(currentDir, target);

        try {
            newDir = newDir.getCanonicalFile();
        } catch (IOException e) {
            System.out.println("cd: " + target + ": No such file or directory");
            return;
        }

        if (newDir.exists() && newDir.isDirectory()) {
            currentDir = newDir;
        } else {
            System.out.println("cd: " + target + ": No such file or directory");
        }
    }

    // ✅ Helper for output redirection
    private static void handleOutput(String text, String outputFile) {
        if (outputFile == null) {
            System.out.println(text);
        } else {
            try (PrintStream ps = new PrintStream(new File(outputFile))) {
                ps.println(text);
            } catch (IOException e) {
                System.out.println("Error writing to file: " + e.getMessage());
            }
        }
    }
}
