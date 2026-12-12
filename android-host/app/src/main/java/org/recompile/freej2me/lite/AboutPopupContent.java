package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Builds the shared, scrollable body for the About popups. */
final class AboutPopupContent {
    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+");

    private AboutPopupContent() { }

    static View create(Activity activity, int textColor, int accentColor) throws IOException {
        boolean english = AppLocalization.isEnglish(activity);
        ProjectInformation.Details details = ProjectInformation.details(activity);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView brand = new TextView(activity);
        SpannableStringBuilder brandText = new SpannableStringBuilder("J2MEX");
        brandText.setSpan(new ForegroundColorSpan(accentColor), 4, 5,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        brand.setText(brandText);
        brand.setTextColor(textColor);
        brand.setTextSize(28);
        brand.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        brand.setGravity(Gravity.CENTER);
        brand.setTextIsSelectable(true);
        LinearLayout.LayoutParams brandParams = wrapWidth();
        brandParams.topMargin = dp(activity, 4);
        content.addView(brand, brandParams);

        TextView metadata = text(activity, 14, textColor);
        metadata.setGravity(Gravity.CENTER);
        metadata.setText((english ? "Version " : "Phiên bản ") + details.version
                + "\n© Tran Van Huong");
        LinearLayout.LayoutParams metadataParams = wrapWidth();
        metadataParams.topMargin = dp(activity, 2);
        content.addView(metadata, metadataParams);

        TextView source = text(activity, 14, accentColor);
        source.setGravity(Gravity.CENTER);
        source.setText(anchor(activity, accentColor,
                english ? "Source code · GitHub" : "Mã nguồn · GitHub",
                "https://github.com/huongdino443/J2MEX"));
        source.setMovementMethod(LinkMovementMethod.getInstance());
        LinearLayout.LayoutParams sourceParams = wrapWidth();
        sourceParams.topMargin = dp(activity, 8);
        content.addView(source, sourceParams);

        addParagraph(content, activity, details.summary, textColor, accentColor, 20);
        addSection(content, activity, english ? "Copyright" : "Bản quyền",
                details.copyright, textColor, accentColor);
        for (ProjectInformation.NoticeSection section : details.noticeSections) {
            addSection(content, activity, section.title, section.body, textColor, accentColor);
        }
        return content;
    }

    private static void addSection(LinearLayout content, Activity activity, String title,
            String body, int textColor, int accentColor) {
        TextView heading = text(activity, 15, textColor);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        heading.setText(title);
        LinearLayout.LayoutParams headingParams = wrapWidth();
        headingParams.topMargin = dp(activity, 18);
        content.addView(heading, headingParams);
        addParagraph(content, activity, body, textColor, accentColor, 4);
    }

    private static void addParagraph(LinearLayout content, Activity activity, String value,
            int textColor, int accentColor, int topMarginDp) {
        TextView paragraph = text(activity, 14, textColor);
        CharSequence linkedText = linkify(activity, value, accentColor);
        paragraph.setText(linkedText);
        if (linkedText instanceof Spanned
                && ((Spanned) linkedText).getSpans(0, linkedText.length(),
                        ClickableSpan.class).length > 0) {
            paragraph.setMovementMethod(LinkMovementMethod.getInstance());
        }
        LinearLayout.LayoutParams params = wrapWidth();
        params.topMargin = dp(activity, topMarginDp);
        content.addView(paragraph, params);
    }

    private static TextView text(Activity activity, int sizeSp, int color) {
        TextView text = new TextView(activity);
        text.setTextColor(color);
        text.setTextSize(sizeSp);
        text.setLineSpacing(dp(activity, 2), 1f);
        text.setTextIsSelectable(true);
        return text;
    }

    private static CharSequence linkify(Activity activity, String source, int accentColor) {
        SpannableStringBuilder output = new SpannableStringBuilder();
        Matcher matcher = URL_PATTERN.matcher(source);
        int cursor = 0;
        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();
            while (end > start && trailingPunctuation(source.charAt(end - 1))) end--;
            if (end <= start) continue;

            String url = source.substring(start, end);
            output.append(source, cursor, start);
            int linkStart = output.length();
            output.append(shortLabel(url, activity));
            output.setSpan(linkSpan(activity, url, accentColor), linkStart, output.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            cursor = end;
        }
        output.append(source, cursor, source.length());
        return output;
    }

    private static CharSequence anchor(Activity activity, int accentColor, String label,
            String url) {
        SpannableStringBuilder result = new SpannableStringBuilder(label);
        result.setSpan(linkSpan(activity, url, accentColor), 0, label.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return result;
    }

    private static ClickableSpan linkSpan(Activity activity, String url, int accentColor) {
        return new ClickableSpan() {
            @Override public void onClick(View view) {
                try {
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception error) {
                    Toast.makeText(activity, AppLocalization.text(activity,
                            "Không thể thực hiện"), Toast.LENGTH_LONG).show();
                }
            }

            @Override public void updateDrawState(TextPaint paint) {
                paint.setColor(accentColor);
                paint.setUnderlineText(false);
            }
        };
    }

    private static String shortLabel(String url, Activity activity) {
        String lower = url.toLowerCase(Locale.ROOT);
        boolean english = AppLocalization.isEnglish(activity);
        if (lower.contains("huongdino443/j2mex")) return "GitHub";
        if (lower.contains("openjdk/jdk8u"))
            return english ? "OpenJDK source" : "Mã nguồn OpenJDK";
        if (lower.contains("angelauramc")) {
            if (lower.contains("/actions/"))
                return english ? "Build workflow" : "Quy trình build";
            return english ? "Android build" : "Bản build Android";
        }
        if (lower.contains("jl-mod-plus")) return "JL-Mod Plus";
        if (lower.contains("j2me-loader")) return "J2ME Loader";
        if (lower.contains("google/material-design-icons")) return "Material Icons";
        try {
            String host = new URI(url).getHost();
            if (host != null) return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception ignored) { }
        return english ? "External link" : "Liên kết ngoài";
    }

    private static boolean trailingPunctuation(char value) {
        return value == '.' || value == ',' || value == ';' || value == ':'
                || value == ')' || value == ']';
    }

    private static LinearLayout.LayoutParams wrapWidth() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private static int dp(Activity activity, float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
