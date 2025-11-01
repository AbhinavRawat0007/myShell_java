import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import java.util.Set;

public class Main {
  public static void main(String[] args) throws Exception {
    Set<String> builtins = Set.of("echo", "exit", "type");
    Scanner scanner = new Scanner(System.in);

    while (true) {
      System.out.print("$ ");
      String input = scanner.nextLine().trim();
      if (input.isEmpty())
        continue;

      String[] parts = input.split(" ");
      String command = parts[0];
      String[] arguments = parts.length > 1 ? java.util.Arrays.copyOfRange(parts, 1, parts.length) : new String[0];

      // handle builtins
      if (command.equals("exit") || input.equals("exit 0")) {
        break;
      } else if (command.equals("echo")) {
        System.out.println(String.join(" ", arguments));
      } else if (command.equals("type")) {
        handleType(arguments, builtins);
      } else {
        runExternalCommand(command, arguments);
      }
    }

    scanner.close();
  }

  private static void handleType(String[] args, Set<String> builtins) {
    if (args.length == 0)
      return;
    String cmd = args[0];

    if (builtins.contains(cmd)) {
      System.out.printf("%s is a shell builtin%n", cmd);
      return;
    }

    String path = getPath(cmd);
    if (path != null) {
      System.out.printf("%s is %s%n", cmd, path);
    } else {
      System.out.printf("%s: not found%n", cmd);
    }
  }

  private static void runExternalCommand(String command, String[] args) throws IOException, InterruptedException {
    String path = getPath(command);
    if (path == null) {
      System.out.printf("%s: command not found%n", command);
      return;
    }

    // Construct full command array
    String[] fullCommand = new String[args.length + 1];
    fullCommand[0] = command; // pass only the command name as argv[0]
    System.arraycopy(args, 0, fullCommand, 1, args.length);

    ProcessBuilder pb = new ProcessBuilder(fullCommand);
    pb.directory(new File("."));
    pb.redirectErrorStream(true);
    pb.environment().put("PATH", System.getenv("PATH"));
    pb.command().set(0, path); // set executable path separately

    Process process = pb.start();

    // Output everything from the process
    process.getInputStream().transferTo(System.out);

    process.waitFor();
  }

  private static String getPath(String command) {
    String[] pathList = System.getenv("PATH").split(File.pathSeparator);

    // search from right to left (Codecrafters expects this order)
    for (int i = pathList.length - 1; i >= 0; i--) {
      Path fullPath = Path.of(pathList[i], command);
      if (Files.isRegularFile(fullPath) && Files.isExecutable(fullPath)) {
        return fullPath.toString();
      }
    }

    return null;
  }
}
