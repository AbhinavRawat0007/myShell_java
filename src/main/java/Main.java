import java.io.*;
import java.util.*;

public class Main {

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            System.out.flush();

            if (!scanner.hasNextLine())
                break;
            String inputLine = scanner.nextLine().trim();
            if (inputLine.isEmpty())
                continue;

            if (inputLine.equals("exit 0")) {
                break;
            }

            handleCommand(inputLine);
        }
    }

    private static void handleCommand(String inputLine) {
        try {
            // Handle output redirection like "ls > file.txt" or "echo hi 1> file.txt"
            if (inputLine.contains(">")) {
                handleRedirection(inputLine);
                return;
            }

            // Split command normally
            List<String> tokens = new ArrayList<>(Arrays.asList(inputLine.split("\\s+")));
            String cmd = tokens.get(0);

            // Built-in 'echo' handling
            if (cmd.equals("echo")) {
                printEcho(tokens);
                return;
            }

            // External command
            runExternal(tokens);

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleRedirection(String inputLine) throws IOException, InterruptedException {
        // Example: echo 'Hello Emily' 1> /tmp/bar/qux.md
        String[] parts = inputLine.split(">");
        if (parts.length < 2)
            return;

        String left = parts[0].trim();
        String right = parts[1].trim();

        // remove optional "1" (e.g., "1>")
        if (right.startsWith("1"))
            right = right.substring(1).trim();

        File outFile = new File(right);

        List<String> cmdParts = new ArrayList<>(Arrays.asList(left.split("\\s+")));
        String cmd = cmdParts.get(0);

        // Built-in echo redirect handling
        if (cmd.equals("echo")) {
            try (FileOutputStream fos = new FileOutputStream(outFile);
                    PrintWriter writer = new PrintWriter(fos)) {

                // Join message after 'echo'
                String message = left.substring(4).trim();

                // Strip quotes if present
                if ((message.startsWith("'") && message.endsWith("'")) ||
                        (message.startsWith("\"") && message.endsWith("\""))) {
                    message = message.substring(1, message.length() - 1);
                }

                writer.println(message);
            }
            return;
        }

        // External command redirection
        ProcessBuilder pb = new ProcessBuilder(cmdParts);
        pb.redirectOutput(outFile);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process process = pb.start();
        process.waitFor();
    }

    private static void runExternal(List<String> tokens) throws IOException, InterruptedException {
        String cmd = tokens.get(0);
        ProcessBuilder pb = new ProcessBuilder(tokens);
        pb.inheritIO();
        Process process = pb.start();
        process.waitFor();
    }

    private static void printEcho(List<String> tokens) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < tokens.size(); i++) {
            sb.append(tokens.get(i));
            if (i < tokens.size() - 1)
                sb.append(" ");
        }

        String message = sb.toString();

        // Strip surrounding quotes
        if ((message.startsWith("'") && message.endsWith("'")) ||
                (message.startsWith("\"") && message.endsWith("\""))) {
            message = message.substring(1, message.length() - 1);
        }

        System.out.println(message);
    }
}
