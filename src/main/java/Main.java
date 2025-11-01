import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {
        // Uncomment this block to pass the first stage
        while (true) {
            System.out.print("$ ");

            Scanner scanner = new Scanner(System.in);
            String input = scanner.nextLine();

            var commandArgs = input.split("\\s", 2);
            var command = Command.from(commandArgs[0]);

            var path = System.getenv("PATH");

            switch (command) {
                case Exit -> {
                    return;
                }
                case Type -> {
                    var typeCommand = Command.from(commandArgs[1]);

                    if (typeCommand != Command.NONE) {

                        System.out.println(typeCommand.getValue() + " is a shell builtin");

                        continue;
                    }

                    var paths = path.split(":");

                    var flag = true;

                    for (String s : paths) {
                        File file = new File(s, commandArgs[1]);
                        if (!flag) {
                            break;
                        }
                        if (file.exists()) {
                            System.out.println(commandArgs[1] + " is " + file.getAbsolutePath());
                            flag = false;
                        }
                    }

                    if (flag) {
                        System.out.println(commandArgs[1] + ": not found");
                    }
                }
                case Echo -> System.out.println(commandArgs[1]);
                case PWD -> System.out.println(System.getProperty("user.dir"));
                case NONE -> {
                    var paths = path.split(":");
                    var flag = true;

                    for (String s : paths) {
                        File file = new File(s, commandArgs[0]);
                        if (!flag) {
                            break;
                        }
                        if (file.exists()) {
                            var processBuilder = new ProcessBuilder(input.split(" "));
                            var process = processBuilder.start();

                            BufferedReader reader = new BufferedReader(
                                    new InputStreamReader(process.getInputStream()));
                            String line;
                            while ((line = reader.readLine()) != null) {
                                System.out.println(line);
                            }
                            flag = false;
                        }
                    }

                    if (flag) {
                        System.out.println(commandArgs[0] + ": not found");
                    }
                }
            }
        }
    }
}
