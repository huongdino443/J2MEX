package org.recompile.freej2me.lite;

import android.app.Activity;
import android.app.Application;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Process;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Captures app crashes and recent lifecycle/configuration breadcrumbs for diagnosis. */
public final class J2MEXApplication extends Application {
    private static final String TAG = "J2MEXCrashDiagnostics";
    private static final int MAX_BREADCRUMBS = 120;
    private static final Object BREADCRUMB_LOCK = new Object();
    private static final Object SESSION_LOG_LOCK = new Object();
    private static final ArrayDeque<String> BREADCRUMBS = new ArrayDeque<>();
    private static final AtomicBoolean WRITING_CRASH = new AtomicBoolean();
    private static final ExecutorService LOGCAT_WORKER =
            Executors.newSingleThreadExecutor();
    private static final int MAX_LOGCAT_CHARACTERS = 1_500_000;
    private static volatile Context appContext;
    private static volatile Uri sessionLogUri;

    @Override public void onCreate() {
        super.onCreate();
        if (!BuildConfig.DIAGNOSTIC_BUILD) return;
        appContext = getApplicationContext();
        installCrashHandler();
        registerLifecycleDiagnostics();
        startSessionLog();
        capturePreviousLogcatAsync();
        record("Diagnostic session started");
    }

    private void installCrashHandler() {
        Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            if (WRITING_CRASH.compareAndSet(false, true)) {
                try {
                    String report = createCrashReport(thread, error);
                    writePrivateCopy(report);
                    writeDownloadsCopy(report);
                    Log.e(TAG, "Crash report saved to Downloads/J2MEX.", error);
                } catch (Throwable loggingError) {
                    Log.e(TAG, "Could not save crash report.", loggingError);
                }
            }
            if (previous != null) {
                previous.uncaughtException(thread, error);
            } else {
                Process.killProcess(Process.myPid());
                System.exit(10);
            }
        });
    }

    private void registerLifecycleDiagnostics() {
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity activity, Bundle state) {
                recordActivity("created", activity);
            }

            @Override public void onActivityStarted(Activity activity) {
                recordActivity("started", activity);
            }

            @Override public void onActivityResumed(Activity activity) {
                recordActivity("resumed", activity);
            }

            @Override public void onActivityPaused(Activity activity) {
                recordActivity("paused", activity);
            }

            @Override public void onActivityStopped(Activity activity) {
                recordActivity("stopped", activity);
            }

            @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {
                recordActivity("save-state", activity);
            }

            @Override public void onActivityDestroyed(Activity activity) {
                recordActivity("destroyed", activity);
            }
        });
        registerComponentCallbacks(new android.content.ComponentCallbacks() {
            @Override public void onConfigurationChanged(Configuration configuration) {
                record("Configuration changed: orientation="
                        + orientationName(configuration.orientation)
                        + ", screenDp=" + configuration.screenWidthDp + "x"
                        + configuration.screenHeightDp);
            }

            @Override public void onLowMemory() {
                Runtime runtime = Runtime.getRuntime();
                record("Low memory callback: heapUsed="
                        + (runtime.totalMemory() - runtime.freeMemory())
                        + ", heapMax=" + runtime.maxMemory());
            }
        });
    }

    private static void recordActivity(String phase, Activity activity) {
        Configuration configuration = activity.getResources().getConfiguration();
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        android.content.Intent intent = activity.getIntent();
        record("Activity " + phase + ": " + activity.getClass().getName()
                + ", taskId=" + activity.getTaskId()
                + ", taskRoot=" + activity.isTaskRoot()
                + ", finishing=" + activity.isFinishing()
                + ", intentAction=" + (intent == null ? null : intent.getAction())
                + ", intentFlags=0x" + (intent == null ? "0"
                        : Integer.toHexString(intent.getFlags()))
                + ", orientation=" + orientationName(configuration.orientation)
                + ", screenDp=" + configuration.screenWidthDp + "x"
                + configuration.screenHeightDp
                + ", pixels=" + metrics.widthPixels + "x" + metrics.heightPixels);
    }

    static void record(String message) {
        String line = timestamp() + " " + message.replace('\n', ' ');
        synchronized (BREADCRUMB_LOCK) {
            while (BREADCRUMBS.size() >= MAX_BREADCRUMBS) BREADCRUMBS.removeFirst();
            BREADCRUMBS.addLast(line);
        }
        appendSessionLog(line);
    }

    private static void startSessionLog() {
        Context context = appContext;
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, "J2MEX-session-"
                + fileTimestamp() + "-pid" + Process.myPid() + ".txt");
        values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/J2MEX");
        values.put(MediaStore.MediaColumns.IS_PENDING, 0);
        try {
            sessionLogUri = context.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        } catch (Throwable error) {
            Log.w(TAG, "Could not create the session log in Downloads.", error);
        }
    }

    private static void appendSessionLog(String line) {
        Context context = appContext;
        Uri uri = sessionLogUri;
        if (context == null || uri == null) return;
        synchronized (SESSION_LOG_LOCK) {
            try {
                OutputStream output = context.getContentResolver()
                        .openOutputStream(uri, "wa");
                if (output == null) return;
                try (OutputStream stream = output) {
                    stream.write((line + '\n').getBytes(StandardCharsets.UTF_8));
                    stream.flush();
                }
            } catch (Throwable error) {
                sessionLogUri = null;
                Log.w(TAG, "Could not append to the session log.", error);
            }
        }
    }

    private static void capturePreviousLogcatAsync() {
        LOGCAT_WORKER.execute(() -> {
            String logcat;
            try {
                logcat = readLogcatSnapshot();
            } catch (Exception error) {
                logcat = "Could not collect logcat: " + error + '\n';
            }
            String name = "J2MEX-logcat-" + fileTimestamp()
                    + "-pid" + Process.myPid() + ".txt";
            try {
                writeDownloadsTextFile(name, logcat);
                Log.i(TAG, "Logcat snapshot saved to Downloads/J2MEX/" + name);
            } catch (Exception error) {
                Log.w(TAG, "Could not save the logcat snapshot.", error);
            }
        });
    }

    private static String readLogcatSnapshot() throws IOException, InterruptedException {
        String command = "/system/bin/logcat -d -b main -b system -b crash"
                + " -v threadtime -t 1800";
        java.lang.Process logcat = new ProcessBuilder(
                "/system/bin/logcat", "-d",
                "-b", "main", "-b", "system", "-b", "crash",
                "-v", "threadtime", "-t", "1800")
                .redirectErrorStream(true)
                .start();
        StringBuilder output = new StringBuilder(64 * 1024);
        output.append("J2MEX logcat snapshot\n")
                .append("Captured: ").append(timestamp()).append('\n')
                .append("Command: ").append(command).append("\n\n");
        boolean truncated = false;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(logcat.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
                if (output.length() >= MAX_LOGCAT_CHARACTERS) {
                    truncated = true;
                    logcat.destroy();
                    break;
                }
            }
        }
        int exitCode = logcat.waitFor();
        if (truncated) output.append("\n[Truncated at the diagnostic size limit.]\n");
        output.append("\nlogcat exit code: ").append(exitCode).append('\n');
        return output.toString();
    }

    private static String createCrashReport(Thread thread, Throwable error) {
        Context context = appContext;
        StringBuilder report = new StringBuilder(8192);
        report.append("J2MEX crash diagnostic\n")
                .append("Time: ").append(timestamp()).append('\n')
                .append("Package: ").append(context == null ? "unknown"
                        : context.getPackageName()).append('\n')
                .append("Version: ").append(version(context)).append('\n')
                .append("Device: ").append(Build.MANUFACTURER).append(' ')
                .append(Build.MODEL).append('\n')
                .append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                .append("Process: ").append(processName()).append(" (pid ")
                .append(Process.myPid()).append(", uid ").append(Process.myUid()).append(")\n")
                .append("Thread: ").append(thread.getName()).append(" (id ")
                .append(thread.getId()).append(")\n");
        if (context != null) {
            Configuration configuration = context.getResources().getConfiguration();
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            report.append("Configuration: orientation=")
                    .append(orientationName(configuration.orientation))
                    .append(", screenDp=").append(configuration.screenWidthDp)
                    .append('x').append(configuration.screenHeightDp)
                    .append(", pixels=").append(metrics.widthPixels)
                    .append('x').append(metrics.heightPixels).append('\n');
        }
        Runtime runtime = Runtime.getRuntime();
        report.append("Heap: used=")
                .append(runtime.totalMemory() - runtime.freeMemory())
                .append(", max=").append(runtime.maxMemory()).append('\n');
        report.append("\nRecent lifecycle/configuration events:\n");
        synchronized (BREADCRUMB_LOCK) {
            for (String breadcrumb : BREADCRUMBS) {
                report.append(breadcrumb).append('\n');
            }
        }
        report.append("\nUncaught exception:\n");
        StringWriter stack = new StringWriter();
        error.printStackTrace(new PrintWriter(stack));
        report.append(stack);
        return report.toString();
    }

    private static void writePrivateCopy(String report) throws IOException {
        Context context = appContext;
        if (context == null) return;
        File directory = new File(context.getFilesDir(), "diagnostics");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create private diagnostic directory.");
        }
        File file = new File(directory, "latest-crash.txt");
        try (FileOutputStream output = new FileOutputStream(file, false)) {
            output.write(report.getBytes(StandardCharsets.UTF_8));
            output.flush();
        }
    }

    private static void writeDownloadsCopy(String report) throws IOException {
        writeDownloadsTextFile("J2MEX-crash-" + fileTimestamp()
                + "-pid" + Process.myPid() + ".txt", report);
    }

    private static void writeDownloadsTextFile(String name, String text) throws IOException {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        Context context = appContext;
        if (context == null) return;

        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/J2MEX");
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);

        Uri fileUri = context.getContentResolver().insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (fileUri == null) throw new IOException("Could not create Downloads report.");
        boolean completed = false;
        try {
            OutputStream output = context.getContentResolver().openOutputStream(fileUri, "w");
            if (output == null) throw new IOException("Could not open Downloads report.");
            try (OutputStream stream = output) {
                stream.write(text.getBytes(StandardCharsets.UTF_8));
                stream.flush();
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.MediaColumns.IS_PENDING, 0);
            context.getContentResolver().update(fileUri, ready, null, null);
            completed = true;
        } finally {
            if (!completed) context.getContentResolver().delete(fileUri, null, null);
        }
    }

    private static String version(Context context) {
        if (context == null) return "unknown";
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28
                    ? info.getLongVersionCode() : info.versionCode;
            return info.versionName + " (" + code + ")";
        } catch (Exception ignored) {
            return "unknown";
        }
    }

    private static String processName() {
        if (Build.VERSION.SDK_INT >= 28) return Application.getProcessName();
        return "pid-" + Process.myPid();
    }

    private static String orientationName(int orientation) {
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) return "landscape";
        if (orientation == Configuration.ORIENTATION_PORTRAIT) return "portrait";
        return "undefined";
    }

    private static String timestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US)
                .format(new Date());
    }

    private static String fileTimestamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US)
                .format(new Date());
    }
}
