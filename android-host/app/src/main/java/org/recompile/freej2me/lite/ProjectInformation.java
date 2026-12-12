package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class ProjectInformation {
    private static final String VIETNAMESE_NOTICE_MARKER = "BẢN TIẾNG VIỆT";
    private static final String VIETNAMESE_NOTICE_START =
            "J2MEX — ứng dụng Android hỗ trợ chạy trò chơi Java ME";

    private ProjectInformation() { }

    static final class NoticeSection {
        final String title;
        final String body;

        NoticeSection(String title, String body) {
            this.title = title;
            this.body = body;
        }
    }

    static final class Details {
        final String version;
        final String summary;
        final String copyright;
        final List<NoticeSection> noticeSections;

        Details(String version, String summary, String copyright,
                List<NoticeSection> noticeSections) {
            this.version = version;
            this.summary = summary;
            this.copyright = copyright;
            this.noticeSections = noticeSections;
        }
    }

    static Details details(Activity activity) throws IOException {
        boolean english = AppLocalization.isEnglish(activity);
        List<NoticeSection> sections = noticeSections(activity, english);
        String version = "unknown";
        try {
            PackageInfo packageInfo = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0);
            if (packageInfo.versionName != null) version = packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException ignored) { }

        String summary = english
                ? "J2MEX is an Android application for running Java ME games. "
                        + "It brings together a game library, per-game settings, "
                        + "customizable touch controls, and tools for managing game files "
                        + "and saved data."
                : "J2MEX là ứng dụng Android hỗ trợ chạy trò chơi Java ME. "
                        + "Ứng dụng tích hợp thư viện game, thiết lập riêng cho từng game, "
                        + "điều khiển cảm ứng tùy chỉnh và công cụ quản lý tệp, dữ liệu game.";
        String copyright = english
                ? "Copyright for the original source code, interface design, "
                        + "and original modifications belongs to Tran Van Huong. Components "
                        + "and code adapted from related projects remain subject to their "
                        + "respective licenses."
                : "Bản quyền đối với mã nguồn, thiết kế giao diện và các chỉnh sửa "
                        + "nguyên gốc thuộc về tác giả Tran Van Huong. Các thành phần và mã "
                        + "được chuyển thể từ các dự án liên quan vẫn tuân theo giấy phép "
                        + "tương ứng.";
        return new Details(version, summary, copyright, sections);
    }

    private static List<NoticeSection> noticeSections(Activity activity, boolean english)
            throws IOException {
        String notice = HostFiles.readAsset(activity, "NOTICE.txt");
        int vietnameseMarker = notice.indexOf(VIETNAMESE_NOTICE_MARKER);
        int vietnameseStart = notice.indexOf(VIETNAMESE_NOTICE_START, vietnameseMarker);
        if (vietnameseMarker < 0 || vietnameseStart < 0) {
            throw new IOException("Không tìm thấy phần thông báo giấy phép.");
        }
        int englishEnd = notice.lastIndexOf("\n────────────────", vietnameseMarker);
        String selectedNotice = english
                ? notice.substring(0, englishEnd >= 0 ? englishEnd : vietnameseMarker).trim()
                : notice.substring(vietnameseStart).trim();
        int firstLineBreak = selectedNotice.indexOf('\n');
        String body = firstLineBreak >= 0
                ? selectedNotice.substring(firstLineBreak + 1).trim() : "";
        String[] lines = body.split("\\r?\\n", -1);
        ArrayList<NoticeSection> result = new ArrayList<>();
        String title = english ? "Project information" : "Thông tin dự án";
        StringBuilder content = new StringBuilder();
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (isSectionHeading(line)) {
                addNoticeSection(result, title, content);
                title = sentenceCase(line, english);
                content.setLength(0);
            } else {
                if (content.length() > 0) content.append('\n');
                content.append(rawLine);
            }
        }
        addNoticeSection(result, title, content);
        return result;
    }

    private static boolean isSectionHeading(String line) {
        if (line.length() < 3 || line.length() > 90) return false;
        boolean hasLetter = false;
        for (int index = 0; index < line.length(); index++) {
            if (Character.isLetter(line.charAt(index))) {
                hasLetter = true;
                if (Character.isLowerCase(line.charAt(index))) return false;
            }
        }
        return hasLetter;
    }

    private static String sentenceCase(String heading, boolean english) {
        String lower = heading.toLowerCase(english ? Locale.ENGLISH : new Locale("vi"));
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static void addNoticeSection(List<NoticeSection> result, String title,
            StringBuilder body) {
        String text = body.toString().trim();
        if (!text.isEmpty()) result.add(new NoticeSection(title, text));
    }
}
