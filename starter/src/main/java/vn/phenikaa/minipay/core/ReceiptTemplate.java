package vn.phenikaa.minipay.core;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Renders only fixed placeholders; template text is never interpreted as a format string. */
public final class ReceiptTemplate {
    private ReceiptTemplate() { }
    public static final String DEFAULT = "Giao dich ${id}: ${from} -> ${to}, so tien ${amount}";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{(from|to|amount|id)}");

    public static String render(String template, Map<String, String> values) {
        String safe = vn.phenikaa.minipay.core.Validators.canonical(template, 200, false);
        Matcher matcher = PLACEHOLDER.matcher(safe);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) matcher.appendReplacement(result, Matcher.quoteReplacement(values.getOrDefault(matcher.group(1), "")));
        matcher.appendTail(result);
        return result.toString();
    }
}
