import java.io.File;
import java.io.IOException;
import java.util.Scanner;
import java.util.Set;

public class Main {
    static Set<String> commandSet = Set.of("exit", "echo", "type", "pwd", "cd");

    public static void main(String[] args) throws Exception {
        boolean loop = true;
        Scanner scanner = new Scanner(System.in);

        do {
            System.out.print("$ ");
            String command = scanner.nextLine();
            String[] parts = command.split(" ");

            switch (parts[0]) {
                case "exit":
                    loop = false;
                    break;
                case "echo":
                    executeEcho(parts);
                    break;
                case "type":
                    executeType(parts);
                    break;
                case "pwd":
                    System.out.println(System.getProperty("user.dir"));
                    break;
                case "cd":
                    executeCD(parts);
                    break;
                default:
                    executeExternalCommand(parts);
                    break;
            }
        } while (loop);

        scanner.close();
    }

    private static void executeCD(String[] parts) {
        if (parts.length == 2) {
            File dir = new File(parts[1]);
            if (dir.exists() && dir.isDirectory()) {
                System.setProperty("user.dir", dir.getAbsolutePath());
            } else {
                System.out.println("cd: no such file or directory: " + parts[1]);
            }
        } else if (parts.length > 2) {
            System.out.println("cd: too many arguments");
        } else {
            System.out.println("cd: too few arguments");
        }
    }

    private static void executeType(String[] parts) {
        if (parts.length == 2) {
            String cmd = parts[1];
            if (commandSet.contains(cmd)) {
                System.out.println(cmd + " is a shell builtin");
            } else {
                String path = System.getenv("PATH");
                String[] directories = path.split(System.getProperty("path.separator"));
                for (String dir : directories) {
                    File file = new File(dir, cmd);
                    if (file.exists() && file.canExecute()) {
                        System.out.println(cmd + " is " + file.getAbsolutePath());
                        return;
                    }
                }
                System.out.println(cmd + " not found");
            }
        } else if (parts.length > 2) {
            System.out.println("Type: too many arguments");
        } else {
            System.out.println("type: too few arguments");
        }
    }

    private static void executeEcho(String[] parts) {
        for (int i = 1; i < parts.length; i++) {
            System.out.print(parts[i] + " ");
        }
        System.out.println();
    }

    private static void executeExternalCommand(String[] parts) {
        try {
            ProcessBuilder pb = new ProcessBuilder(parts);
            pb.inheritIO(); // This makes output go directly to console
            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                System.out.println(parts[0] + ": command failed with exit code " + exitCode);
            }
        } catch (IOException e) {
            System.out.println(parts[0] + ": command not found");
        } catch (InterruptedException e) {
            System.out.println(parts[0] + ": command interrupted");
        }
    }
}
