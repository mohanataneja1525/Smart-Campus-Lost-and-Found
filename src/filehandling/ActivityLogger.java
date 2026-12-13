package filehandling;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Thread-safe file and buffer activity logger using synchronized methods,
 * StringBuffer, and FileWriter(..., true) with try-with-resources.
 * Never logs passwords or database credentials.
 */
public class ActivityLogger {

    public static final String DEFAULT_LOG_PATH = "data/logs/campus_activity.log";
    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String logFilePath;
    private final StringBuffer memoryLog = new StringBuffer();

    public ActivityLogger() {
        this(DEFAULT_LOG_PATH);
    }

    public ActivityLogger(String logFilePath) {
        if (logFilePath == null || logFilePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Log file path cannot be empty.");
        }
        this.logFilePath = logFilePath.trim();
    }

    public synchronized void log(String actor, String action) throws IOException {
        String safeActor = sanitize(actor != null ? actor.trim() : "SYSTEM");
        String safeAction = sanitize(action != null ? action.trim() : "");
        String line = String.format("[%s] [%s] %s",
                LocalDateTime.now().format(TS_FORMAT), safeActor, safeAction);

        memoryLog.append(line).append(System.lineSeparator());

        File file = new File(logFilePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Could not create log directory: " + parent.getPath());
        }
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(file, StandardCharsets.UTF_8, true))) {
            writer.write(line);
            writer.newLine();
        }
    }

    public synchronized String getInMemoryLog() {
        return memoryLog.toString();
    }

    public String getLogFilePath() {
        return logFilePath;
    }

    private String sanitize(String text) {
        return text.replaceAll("(?i)(password|pass|pwd|secret|token)\\s*[=:]\\s*\\S+", "$1=[REDACTED]");
    }
}
