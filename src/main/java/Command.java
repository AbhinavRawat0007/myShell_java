import java.util.Arrays;

public enum Command {
    Type("type"),
    Echo("echo"),
    Exit("exit"),
    PWD("pwd"),
    NONE("");

    Command(String command) {
        this.value = command;
    }

    private final String value;

    public static Command from(String input) {
        return Arrays.stream(values())
                .filter(command -> command.value.equals(input))
                .findFirst()
                .orElse(NONE);
    }

    public String getValue() {
        return value;
    }
}