
import java.io.File;

public class ValidFunctions {
    static String ValidCommands[] = { "exit", "echo", "type" };
    static String PATH = System.getenv("PATH");

    public static Boolean isValid(String S) {

        String[] words = S.split(" ");
        for (String cmd : ValidCommands) {
            if (words[0].equals(cmd)) {
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }

    public static String findValid(String S) {

        String[] words = S.split(" ");
        for (String cmd : ValidCommands) {
            if (words[0].equals(cmd)) {
                return cmd;
            }
        }
        return "";
    }

    public static void Echo(String str) {
        String[] words = str.split(" ");
        for (int i = 1; i < words.length; i++) {
            System.out.print(words[i] + " ");
        }
        System.out.println();
    }

    public static void Type(String str) {
        String[] words = str.split(" ", 2);
        String Validcmd = ValidFunctions.findValid(words[1]);
        if (!Validcmd.isEmpty()) {
            System.out.println(Validcmd + " is a shell builtin");
        } else {
            String paths[] = PATH.split(":");
            for (String path : paths) {
                String filepath = path + "/" + words[1];
                File file = new File(filepath);
                if (file.exists() && file.canExecute()) {
                    System.out.println(words[1] + " is " + filepath);
                    return;
                }
            }
            System.out.println(words[1] + ": not found");
        }
    }
}