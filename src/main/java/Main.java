import java.io.File;
import java.io.IOException;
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

            if (builtinCommands.contains(command)) {
                switch (command) {
                    case "exit":
                        System.exit(0);
                        break;
                    case "echo":
                        handleEcho(parts);
                        break;
                    case "pwd":
                        System.out.println(currentDir.getAbsolutePath());
                        break;
                    case "type":
                        handleType(parts);
                        break;
                    case "cd":
                        handleCd(parts);
                        break;
                }
            } else {
                handleExternalCommand(parts);
            }

            System.out.print("$ ");
        }
    }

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

    public static void handleEcho(String[] parts) {
        if (parts.length > 1) {
            System.out.println(String.join(" ", Arrays.copyOfRange(parts, 1, parts.length)));
        } else {
            System.out.println();
        }
    }

    // ✅ FIXED handleType(): reversed PATH search order
    public static void handleType(String[] parts) {
        if (parts.length < 2) {
            System.out.println("type: missing operand");
            return;
        }

        String com = parts[1];
        if (builtinCommands.contains(com)) {
            System.out.println(com + " is a shell builtin");
            return;
        }

        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isEmpty()) {
            System.out.println(com + ": not found");
            return;
        }

        String[] dirs = pathEnv.split(File.pathSeparator);
        // ✅ Search from last to first (reverse order)
        for (int i = dirs.length - 1; i >= 0; i--) {
            File file = new File(dirs[i], com);
            if (file.exists() && file.canExecute()) {
                System.out.println(com + " is " + file.getAbsolutePath());
                return;
            }
        }

        System.out.println(com + ": not found");
    }

    public static void handleExternalCommand(String[] parts) {
        String command = parts[0];
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isEmpty()) {
            System.out.println(command + ": command not found");
            return;
        }

        for (String dir : pathEnv.split(File.pathSeparator)) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) {
                try {
                    ProcessBuilder pb = new ProcessBuilder(parts);
                    pb.directory(currentDir);
                    pb.inheritIO();
                    Process p = pb.start();
                    p.waitFor();
                    return;
                } catch (IOException | InterruptedException e) {
                    System.out.println("Error running command: " + e.getMessage());
                    return;
                }
            }
        }
        System.out.println(command + ": command not found");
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
}
