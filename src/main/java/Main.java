import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.Map.Entry;
import java.util.regex.Pattern;

public class Main {
    private static final String CD = "cd";
    private static final String CAT = "cat";
    private static final String EXIT = "exit";
    private static final String ECHO = "echo";
    private static final String TYPE = "type";
    private static final String PWD = "pwd";
    private static final String HOME = "~";
    private static final String SPACE = " ";
    private static final Set<String> builtIns = new HashSet<>(List.of("echo", "exit", "type", "pwd", "cd", "history"));

    private static boolean checkBuiltIns(String type) {
        return builtIns.contains(type);
    }

    private static Entry<Boolean, String> doesFilePathExist(String fileName) {
        String sysPath = System.getenv("PATH");
        String[] paths = sysPath.split(Pattern.quote(File.pathSeparator));

        Entry<Boolean, String> res = new AbstractMap.SimpleEntry<>(false, "");

        for (String path : paths) {
            File file = new File(path, fileName);
            if (file.exists() && file.canExecute()) {
                res = new AbstractMap.SimpleEntry<>(true, fileName + " is " + file.getAbsolutePath());
                return res;
            }
        }
        return res;
    }

    private static boolean executeProgramIfPossible(String command, List<String> args) {
        List<String> cmd = new ArrayList<>();
        cmd.add(command);
        cmd.addAll(args);

        ProcessBuilder builder = new ProcessBuilder(cmd);
        builder.directory(new File(System.getProperty("user.dir")));

        try {
            Process process = builder.start();
            process.getInputStream().transferTo(System.out);
            process.getErrorStream().transferTo(System.err);
            process.waitFor();
            return true;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    private static boolean navigateToDirectory(String instruction) {
        if (instruction.equals(HOME)) {
            System.setProperty("user.dir", System.getenv("HOME"));
            return true;
        }

        File inputPath = new File(instruction);

        LinkedList<String> currentDirectory;

        // Start with root if absolute, or current dir if relative
        if (inputPath.isAbsolute()) {
            currentDirectory = new LinkedList<>();
        } else {
            currentDirectory = new LinkedList<>(Arrays.asList(
                    System.getProperty("user.dir").split(Pattern.quote(File.separator))));
        }

        LinkedList<String> paths = new LinkedList<>(Arrays.asList(
                instruction.split(Pattern.quote(File.separator))));

        for (String path : paths) {
            if (path.isEmpty() || path.equals("."))
                continue;
            if (path.equals("..")) {
                if (!currentDirectory.isEmpty()) {
                    currentDirectory.removeLast();
                }
            } else {
                currentDirectory.add(path);
            }
        }

        String resolvedPath = File.separator + String.join(File.separator, currentDirectory);

        File file = new File(resolvedPath);
        if (!file.exists() || !file.isDirectory()) {
            return false;
        }

        System.setProperty("user.dir", file.getAbsolutePath());
        return true;
    }

    private static String handleEcho(List<String> quote) {
        StringBuilder result = new StringBuilder();

        quote.forEach(v -> {
            if (!result.isEmpty())
                result.append(" ");
            result.append(v.trim());
        });
        return result.toString();
    }

    private static void handleCat(List<String> paths) {

        String currDir = System.getProperty("user.dir");

        for (String path : paths) {
            String processed = path.trim(); // Trim whitespace
            if (processed.isEmpty())
                continue;

            File file = new File(processed);
            if (!file.exists()) {
                file = new File(currDir, processed);
            }

            if (file.exists()) {
                try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        System.out.print(line); // no line breaks
                    }
                } catch (IOException e) {
                    System.err.println("Error reading file: " + e.getMessage());
                }
            } else {
                System.err.println("File not found: " + file.getAbsolutePath());
            }
        }
        System.out.println();
    }

    public static void main(String[] args) throws Exception {
        // Uncomment this block to pass the first stage
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");

            String input = scanner.nextLine();

            InputTokenizer tokenizer = new InputTokenizer();
            List<String> tokens = tokenizer.tokenize(input);

            if (tokens.isEmpty())
                continue;

            String command = tokens.getFirst();
            List<String> arguments = tokens.subList(1, tokens.size());

            switch (command) {
                case EXIT -> System.exit(0);
                case ECHO -> System.out.println(handleEcho(arguments));
                case CAT -> handleCat(arguments);
                case CD -> {
                    String arg = arguments.isEmpty() ? "" : arguments.getFirst();
                    if (!navigateToDirectory(arg)) {
                        System.out.println("cd: " + arg + ": No such file or directory");
                    }
                }
                case PWD -> System.out.println(System.getProperty("user.dir"));
                case TYPE -> {
                    String arg = arguments.isEmpty() ? "" : arguments.getFirst();
                    if (checkBuiltIns(arg))
                        System.out.println(arg + " is a shell builtin");
                    else {
                        Map.Entry<Boolean, String> getPath = doesFilePathExist(arg);
                        if (getPath.getKey()) {
                            System.out.println(getPath.getValue());
                        } else
                            System.out.println(arg + ": not found");
                    }
                }
                default -> {
                    if (!executeProgramIfPossible(command, arguments)) {
                        System.out.println(input + ": command not found");
                    }
                }
            }
        }
    }
}