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
      String[] arguments = parts.length > 1
          ? java.util.Arrays.copyOfRange(parts, 1, parts.length)
          : new String[0];

      // Handle builtins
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

  private static void runExternalCommand(String command, String[] args)
      throws IOException, InterruptedException {

    String path = getPath(command);
    if (path == null) {
      System.out.printf("%s: command not found%n", command);
      return;
    }

    // ✅ Correct argv: argv[0] should be command name, not full path
    String[] fullCommand = new String[args.length + 1];
    fullCommand[0] = command;
    System.arraycopy(args, 0, fullCommand, 1, args.length);

    // ✅ Use path only for process execution, not as argv[0]
    ProcessBuilder pb = new ProcessBuilder();
    pb.command(fullPathArgs(path, fullCommand));
    pb.directory(new File("."));
    pb.redirectErrorStream(true);
    pb.environment().put("PATH", System.getenv("PATH"));

    Process process = pb.start();
    process.getInputStream().transferTo(System.out);
    process.waitFor();
  }

  // Helper: builds array starting with executable path, then argv contents
  private static String[] fullPathArgs(String path, String[] argv) {
    String[] result = new String[argv.length];
    result[0] = path; // executable
    System.arraycopy(argv, 1, result, 1, argv.length - 1);
    return result;
  }

  private static String getPath(String command) {
    String[] pathList = System.getenv("PATH").split(File.pathSeparator);

    for (String dir : pathList) {
      Path fullPath = Path.of(dir, command);
      if (Files.isRegularFile(fullPath) && Files.isExecutable(fullPath)) {
        return fullPath.toString();
      }
    }

    return null;
  }
}
