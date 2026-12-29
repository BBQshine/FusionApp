package net.fusionapp.update;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;

import net.fusionapp.R;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lightweight Markdown -> readable Spannable formatter for GitHub release bodies. */
final class UpdateChangelogFormatter {

    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");

    private UpdateChangelogFormatter() {
    }

    static CharSequence format(Context context, String markdown) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (markdown == null || markdown.trim().isEmpty()) {
            out.append("这个版本没有填写更新日志。");
            return out;
        }
        int accent = context.getColor(R.color.colorAccent);
        String normalized = markdown.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n", -1);
        for (String raw : lines) {
            String line = raw.trim();
            boolean heading = line.startsWith("#");
            boolean bullet = line.startsWith("- ") || line.startsWith("* ");
            if (heading) {
                line = line.replaceFirst("^#+\\s*", "");
            } else if (bullet) {
                line = "•  " + line.substring(2);
            } else if (line.startsWith("> ")) {
                line = line.substring(2);
            }
            String plain = cleanInline(line);
            int start = out.length();
            out.append(plain).append('\n');
            int end = out.length();
            if (heading && plain.length() > 0) {
                out.setSpan(new StyleSpan(Typeface.BOLD), start, end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(accent), start, end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(1.08f), start, end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (plain.startsWith("•  ")) {
                out.setSpan(new ForegroundColorSpan(accent), start, start + 3,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        while (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
            out.delete(out.length() - 1, out.length());
        }
        return out;
    }

    private static String cleanInline(String text) {
        String value = LINK.matcher(text).replaceAll("$1（$2）");
        value = HTML_TAG.matcher(value).replaceAll("");
        value = value.replace("**", "").replace("__", "").replace("`", "");
        value = value.replace("\\|", "|");
        if (value.startsWith("<") && value.endsWith(">") && value.length() > 2) {
            value = value.substring(1, value.length() - 1);
        }
        return value;
    }
}
