import java.util.ArrayList;
import java.util.List;

/**
 * Texts within double quotes, a backslash escapes certain characters like $, `,
 * ", \
 * Texts within single quotes everything is treated like a literal
 * when a space is encountered after outside of quotes it is the end of a token
 */

public class InputTokenizer {
    public List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentValue = new StringBuilder();
        boolean isSingleQuote = false;
        boolean isDoubleQuote = false;
        int n = input.length();

        for (int i = 0; i < n; i++) {
            char c = input.charAt(i);

            switch (c) {
                case '\\':
                    if (isSingleQuote) {
                        currentValue.append('\\');
                    } else if (isDoubleQuote) {
                        if (i + 1 < n) {
                            char next = input.charAt(i + 1);
                            if (next == '"' || next == '\\' || next == '$' || next == '`') {
                                currentValue.append(next);
                                i++;
                            } else {
                                currentValue.append('\\');
                            }
                        }
                    } else {
                        if (i + 1 < n) {
                            currentValue.append(input.charAt(i + 1));
                            i++;
                        }
                    }
                    break;

                case '\'':
                    if (!isDoubleQuote) {
                        isSingleQuote = !isSingleQuote;
                    } else {
                        currentValue.append(c);
                    }
                    break;

                case '"':
                    if (!isSingleQuote) {
                        isDoubleQuote = !isDoubleQuote;
                    } else {
                        currentValue.append(c);
                    }
                    break;

                case ' ':
                case '\t':
                    if (isSingleQuote || isDoubleQuote) {
                        currentValue.append(c);
                    } else {
                        if (!currentValue.isEmpty()) {
                            tokens.add(currentValue.toString());
                            currentValue.setLength(0);
                        }
                    }
                    break;

                default:
                    currentValue.append(c);
            }
        }

        if (!currentValue.isEmpty()) {
            tokens.add(currentValue.toString());
        }

        return tokens;
    }
}