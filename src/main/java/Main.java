import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {
        while (true) {
            System.out.print("$ ");
            Scanner scanner = new Scanner(System.in);
            String input = scanner.nextLine().trim();

            if (input.isEmpty())
                continue;

            var commandArgs = input.split("\\s+", 2);
            var command = Command.from(commandArgs[0]);
            var path = System.getenv("PATH");

            switch (command) {
                case Exit -> {
                    return;
                }

                case Type -> {
                    if (commandArgs.length < 2)
                        continue;
                    var typeCommand = Command.from(commandArgs[1]);

                    if (typeCommand != Command.NONE) {
                        System.out.println(typeCommand.getValue() + " is a shell builtin");
                        continue;
                    }

                    var paths = path.split(":");
                    boolean found = false;

                    // ✅ FIXED: Stop at first match (left-to-right)
                    for (String dir : paths) {
                        File file = new File(dir, commandArgs[1]);
                        if (file.exists() && file.canExecute()) {
                            System.out.println(commandArgs[1] + " is " + file.getAbsolutePath());
                            found = true;
                            break; // ✅ break immediately when found
                        }
                    }

                    if (!found) {
                        System.out.println(commandArgs[1] + ": not found");
                    }
                }

                case Echo -> {
                    if (commandArgs.length > 1)
                        System.out.println(commandArgs[1]);
                    else
                        System.out.println();
                }

                case PWD -> System.out.println(System.getProperty("user.dir"));

                case NONE -> {
                    var paths = path.split(":");
                    boolean found = false;

                    for (String dir : paths) {
                        File file = new File(dir, commandArgs[0]);
                        if (file.exists() && file.canExecute()) {
                            found = true;

                            // ✅ Use /bin/sh -c so argv[0] = command (not full path)
                            var processBuilder = new ProcessBuilder("/bin/sh", "-c", input);
                            processBuilder.redirectErrorStream(true);
                            var process = processBuilder.start();

                            BufferedReader reader = new BufferedReader(
                                    new InputStreamReader(process.getInputStream()));
                            String line;
                            while ((line = reader.readLine()) != null) {
                                System.out.println(line);
                            }
                            process.waitFor();
                            break; // ✅ Stop after running first found executable
                        }
                    }

                    if (!found) {
                        System.out.println(commandArgs[0] + ": not found");
                    }
                }
            }
        }
    }
}
