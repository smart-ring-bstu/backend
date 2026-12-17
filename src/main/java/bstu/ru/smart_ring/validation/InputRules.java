package bstu.ru.smart_ring.validation;

import java.util.Locale;
import java.util.regex.Pattern;

public final class InputRules {
    public static final int NAME_LENGTH = 100;
    public static final int EMAIL_LENGTH = 254;
    public static final int PHONE_LENGTH = 40;
    public static final int PASSWORD_LENGTH = 128;
    public static final int MIN_PASSWORD_LENGTH = 15;

    // Same whitespace as String.prototype.trim() on the web.
    private static final String SPACE = "[\\x09-\\x0D \\xA0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]";
    private static final Pattern EDGES = Pattern.compile("^" + SPACE + "+|" + SPACE + "+\\z");
    public static final String NON_BLANK = "(?s)(?!" + SPACE + "*\\z).*";

    private static final String EMAIL_ATOM = "[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+";
    private static final String DOMAIN_LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?";
    public static final String EMAIL = "(?=[^@]{1,64}@)" + EMAIL_ATOM + "(?:\\." + EMAIL_ATOM + ")*@"
            + DOMAIN_LABEL + "(?:\\." + DOMAIN_LABEL + ")+";
    public static final String PHONE = "(?=(?:[^0-9]*[0-9]){7,15}[^0-9]*\\z)"
            + "\\+?(?:[0-9]|\\([0-9]+\\))(?:[0-9. \\xA0\\u202F-]|\\([0-9]+\\))*(?<![. \\xA0\\u202F-])";

    private InputRules() {}

    public static String trim(String value) {
        return value == null ? null : EDGES.matcher(value).replaceAll("");
    }

    public static String normalizeEmail(String value) {
        return value == null ? null : trim(value).toLowerCase(Locale.ROOT);
    }
}
