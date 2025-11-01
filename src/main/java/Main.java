import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        System.out.print("$ ");
        Scanner Kb = new Scanner(System.in);
        String command = Kb.nextLine();
        // Prints the "<command>: command not found" message
        System.out.println(command + ": command not found");
        main(new String[0]);
    }
}
