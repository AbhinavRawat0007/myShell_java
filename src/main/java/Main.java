import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {

        while (true) {
            System.out.print("$ ");
            Scanner Kb = new Scanner(System.in);
            String command = Kb.nextLine();
            if (command.equals("exit 0"))
                break;
            System.out.println(command + ": command not found");
        }
    }
}