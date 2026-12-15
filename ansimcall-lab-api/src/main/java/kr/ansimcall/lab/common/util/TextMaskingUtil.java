package kr.ansimcall.lab.common.util;

import java.util.regex.Pattern;

public final class TextMaskingUtil {

    private static final Pattern PHONE_PATTERN = Pattern.compile("(01[016789]|02|0[3-6][1-5]|070|080)?[- .]?(\\d{3,4})[- .]?(\\d{4})");
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("\\b\\d{2,6}[- ]?\\d{2,6}[- ]?\\d{4,8}\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    private TextMaskingUtil() {
    }

    public static String mask(String input) {
        if (input == null || input.isBlank()) {
            return input;
        }
        String masked = EMAIL_PATTERN.matcher(input).replaceAll("***@***");
        masked = PHONE_PATTERN.matcher(masked).replaceAll("***-****-****");
        masked = ACCOUNT_PATTERN.matcher(masked).replaceAll("****-****-****");
        return masked;
    }
}
