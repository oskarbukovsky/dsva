// package cz.juunikorn.jGLoC;
package cz.ok1job.cvut.proj.utils;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.StreamHandler;
import java.util.stream.Stream;

import static com.diogonunes.jcolor.Ansi.colorize;
import static com.diogonunes.jcolor.Attribute.TEXT_COLOR;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;

/**
 * Usage:
 * Utility class for application logging with multiple severity levels.
 * Provides colored console output and file logging with automatic rotation.
 * Log files are stored in the "logs" directory and compressed when rotated.
 * 
 * @see java.util.logging.Logger The underlying logging implementation
 * 
 * @version 1.0
 * @since 1.0
 */
public final class LOG {
    private static volatile boolean closed = false;
    private static boolean initialized = false;
    private static Handler stdoutHandler;
    private static Handler fileHandler;

    /**
     * Maximum number of compressed log files to keep per day.
     */
    private static int max_compressed_logs_per_day = 10;
    private static ArchiveExtension archive_extension = ArchiveExtension.GZ;

    /**
     * Sets the maximum number of compressed log files to keep per day.
     * If the limit is exceeded, the oldest logs will be deleted.
     * 
     * @param maxCompressedLogsPerDay The maximum number of compressed logs to keep
     * @throws IllegalArgumentException if the value is less than 1
     */
    public static void setMaxCompressedLogsPerDay(int maxCompressedLogsPerDay) {
        if (maxCompressedLogsPerDay < 1) {
            throw new IllegalArgumentException("Maximum compressed logs per day must be at least 1");
        }
        LOG.max_compressed_logs_per_day = maxCompressedLogsPerDay;
    }

    public static void setArchive(ArchiveExtension archiveExtension) {
        if (archiveExtension == null) {
            throw new IllegalArgumentException("Archive extension cannot be null");
        }
        LOG.archive_extension = archiveExtension;
    }

    /** Archive formats supported by the Zip4j-based log rotation. */
    public static enum ArchiveExtension {
        ZIP(".zip"),
        GZ(".gz");

        private final String value;

        ArchiveExtension(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }
    }

    /**
     * Log severity levels supported by the logging system.
     * 
     * @see #setLevel(LogLevel) For changing the active log level
     */
    public static enum LogLevel {
        /** Finest detail level for tracing execution */
        TRACE,
        /** Detailed information for debugging purposes */
        DEBUG,
        /** Standard operational messages */
        INFO,
        /** Potential issues that aren't immediately problematic */
        WARN,
        /** Serious issues that need attention */
        ERROR
    }

    /**
     * Internal class for representing RGB color values.
     * Used for console output colorization.
     */
    private static final class ColorAttribute {
        public int r;
        public int g;
        public int b;

        public ColorAttribute(int r, int g, int b) {
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    /** The underlying Java Logger instance */
    public static final java.util.logging.Logger Logger = java.util.logging.Logger.getLogger(Logger.class.getName());

    /**
     * Sets the minimum log level to display.
     * Messages below this level will be filtered out.
     * 
     * @param level The minimum log level to display
     */
    public static void setLevel(LogLevel level) {
        switch (level) {
            case TRACE -> Logger.setLevel(Level.FINEST);
            case DEBUG -> Logger.setLevel(Level.FINE);
            case INFO -> Logger.setLevel(Level.INFO);
            case WARN -> Logger.setLevel(Level.WARNING);
            case ERROR -> Logger.setLevel(Level.SEVERE);
        }
    }

    /**
     * Converts an exception's stack trace to a string.
     * 
     * @param exception The exception to convert
     * @return String representation of the stack trace
     */
    private static String getStackTrace(Throwable exception) {
        try (StringWriter stringWriter = new StringWriter()) {
            exception.printStackTrace(new PrintWriter(stringWriter));
            return stringWriter.toString().replaceAll("[\\r\\n]+$", "");
        } catch (IOException e) {
            return "Error while getting stack trace: " + e.getMessage();
        }
    }

    private static String resolveCallerClassName() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(frames -> frames
                        .skip(2)
                        .filter(frame -> !frame.getClassName().equals(LOG.class.getName()))
                        .findFirst()
                        .map(StackWalker.StackFrame::getClassName)
                        .orElse("unknown"));
    }

    private static void log(Level level, String message) {
        if (closed) {
            return;
        }
        initialize();
        Logger.logp(level, resolveCallerClassName(), "log", message);
    }

    private static void log(Level level, String message, Throwable throwable) {
        if (closed) {
            return;
        }
        initialize();
        Logger.logp(level, resolveCallerClassName(), "log", message, throwable);
    }

    /**
     * Logs a debug message.
     * For detailed information during development.
     * 
     * @param message The debug message to log
     */
    public static void debug(String message) {
        log(Level.FINE, message);
    }

    /**
     * Logs an informational message.
     * For regular operational messages.
     * 
     * @param message The info message to log
     */
    public static void info(String message) {
        log(Level.INFO, message);
    }

    /**
     * Logs a warning message.
     * For potential issues that aren't critical.
     * 
     * @param message The warning message to log
     */
    public static void warn(String message) {
        log(Level.WARNING, message);
    }

    /**
     * Logs an error message. (Does not throw)
     * For serious issues that need attention.
     * 
     * @param message The error message to log
     */
    public static void error(String message) {
        log(Level.SEVERE, message);
    }

    /**
     * Logs and rethrows an exception.
     * 
     * @param <E>       The type of exception to log and rethrow
     * @param message   The error message to log
     * @param exception The exception to log and rethrow
     * @throws E The original exception is rethrown
     */
    public static <E extends Throwable> void error(String message, E exception) throws E {
        LOG.error(message, exception, true);
        throw exception;
    }

    /**
     * Logs an exception. (Does not rethrow)
     * 
     * @param <E>       The type of exception to log
     * @param message   The error message to log
     * @param exception The exception to log and rethrow
     * @param notThrow  Not used, but required for method signature. Anything passed
     *                  here make log not throw.
     */
    public static <E extends Throwable> void error(String message, E exception, Object notThrow) {
        if (closed) {
            return;
        }
        log(Level.SEVERE, message + ": " + getStackTrace(exception), exception);
    }

    /**
     * Logs and rethrows an exception.
     * 
     * @param <E>       The type of exception to log and rethrow
     * @param exception The exception to log and rethrow
     * @throws E The original exception is rethrown
     */
    public static <E extends Throwable> void error(E exception) throws E {
        LOG.error(exception, true);
        throw exception;
    }

    /**
     * Logs an exception. (Does not rethrow)
     * 
     * @param <E>       The type of exception to log
     * @param exception The exception to log and rethrow
     * @param notThrow  Not used, but required for method signature. Anything passed
     *                  here make log not throw.
     */
    public static <E extends Throwable> void error(E exception, Object notThrow) {
        if (closed) {
            return;
        }
        log(Level.SEVERE, getStackTrace(exception), exception);
    }

    /**
     * Logs trace information for an exception and rethrows.
     * 
     * @param <E>       The type of exception to log and rethrow
     * @param exception The exception to log and rethrow
     * @throws E The original exception is rethrown
     */
    public static <E extends Throwable> void trace(E exception) throws E {
        LOG.trace(exception, true);
        throw exception;
    }

    /**
     * Logs trace information for an exception. (Does not rethrow)
     * 
     * @param <E>       The type of exception to log
     * @param exception The exception to log and rethrow
     * @param notThrow  Not used, but required for method signature. Anything passed
     */
    public static <E extends Throwable> void trace(E exception, Object notThrow) {
        if (closed) {
            return;
        }
        log(Level.FINER, getStackTrace(exception), exception);
    }

    /**
     * Formats a log record for output.
     * Applies different formatting for console vs file output.
     * 
     * @param record        The log record to format
     * @param dateFormatter Date formatter to use
     * @param console       Whether output is for console (true) or file (false)
     * @return The formatted log message
     */
    private static String formatLog(LogRecord record, SimpleDateFormat dateFormatter, boolean console) {
        StringBuilder result = new StringBuilder();
        String time = dateFormatter.format(new Date(record.getMillis()));
        String level;
        ColorAttribute color = switch (record.getLevel().getName()) {
            case "SEVERE" -> {
                level = "ERROR";
                yield new ColorAttribute(255, 0, 0);
            }
            case "WARNING" -> {
                level = "WARN";
                yield new ColorAttribute(255, 196, 0);
            }
            case "INFO" -> {
                level = "INFO";
                yield new ColorAttribute(0, 0, 255);
            }
            case "FINE" -> {
                level = "DEBUG";
                yield new ColorAttribute(152, 16, 255);
            }
            default -> {
                level = "TRACE";
                yield new ColorAttribute(255, 96, 96);
            }
        };
        String sourceClass = record.getSourceClassName();
        if (sourceClass == null || sourceClass.isBlank()) {
            sourceClass = record.getLoggerName();
        }

        result.append("[").append(time);
        if (console) {
            result.append(" ");
        } else {
            result.append("] [").append(Thread.currentThread().getName()).append("/");
        }
        result.append(level);
        result.append("]");
        if (console) {
            result.append(":");
        } else {
            result.append(" [").append(sourceClass).append("/]:");
        }
        result.append(" ").append(record.getMessage()).append(" ").append("\n");
        if (console) {
            return colorize(result.toString(), TEXT_COLOR(color.r, color.g, color.b));
        }
        return result.toString();
    }

    /**
     * Gets the path for the next available log file.
     * Manages log rotation and deletion of old logs.
     * 
     * @param dir       Directory for log files
     * @param baseDate  Base date string for the filename
     * @param extension File extension to use
     * @return Path to use for the next log file
     * @throws Throwable if an error occurs while managing log files
     * @see Const#MAX_COMPRESSED_LOGS_PER_DAY For maximum log files kept
     */
    private static Path getNextAvailableFilePath(Path dir, String baseDate, String extension) throws Throwable {
        List<String> logs = Stream.of(dir.toFile().listFiles())
                .filter(file -> file.getName().contains(baseDate) && file.getName().endsWith(extension))
                .sorted((f1, f2) -> {
                    String name1 = f1.getName();
                    String name2 = f2.getName();
                    int index1 = Integer.parseInt(name1.substring(name1.lastIndexOf("_") + 1, name1.indexOf(".")));
                    int index2 = Integer.parseInt(name2.substring(name2.lastIndexOf("_") + 1, name2.indexOf(".")));
                    return Integer.compare(index1, index2);
                })
                .map(File::getName)
                .toList();

        int highestIndex = !logs.isEmpty() ? Integer
                .parseInt(logs.getLast().substring(logs.getLast().lastIndexOf("_") + 1, logs.getLast().indexOf(".")))
                : -1;

        if (logs.toArray().length >= LOG.max_compressed_logs_per_day) {
            for (int i = 0; i < logs.toArray().length - LOG.max_compressed_logs_per_day + 1; i++) {
                Path oldPath = dir.resolve(logs.get(i));
                try {
                    Files.delete(oldPath);
                } catch (IOException e) {
                    error("Error while deleting old log file", e, true);
                }
            }
        }

        return dir.resolve(baseDate + "_" + (highestIndex + 1) + extension);
    }

    public static synchronized void close() {
        close(null);
    }

    public static synchronized void close(String message) {
        if (closed) {
            return;
        }
        closed = true;
        Logger.setUseParentHandlers(false);

        if (message != null && !message.isBlank() && System.out != null) {
            try {
                String time = new SimpleDateFormat("HH:mm:ss").format(new Date());
                System.out.println(colorize("[" + time + "] [INFO] " + message, TEXT_COLOR(0, 0, 255)));
            } catch (Exception ignored) {
                // no-op: shutdown may be in progress and stdout may already be invalid
            }
        }

        if (fileHandler != null) {
            try {
                fileHandler.close();
            } catch (Exception ignored) {
                // no-op
            }
            Logger.removeHandler(fileHandler);
            fileHandler = null;
        }

        if (stdoutHandler != null) {
            try {
                stdoutHandler.flush();
            } catch (Exception ignored) {
                // no-op
            }
            Logger.removeHandler(stdoutHandler);
            stdoutHandler = null;
        }
    }

    private static synchronized void initialize() {
        if (initialized || closed) {
            return;
        }
        initialized = true;

        stdoutHandler = new StreamHandler(System.out, new SimpleFormatter()) {
            @Override
            public void publish(LogRecord record) {
                if (closed || record == null || System.out == null) {
                    return;
                }
                try {
                    super.publish(record);
                    flush();
                } catch (NullPointerException | IllegalStateException ignored) {
                    // console stream is already closed or the handler is being torn down
                }
            }

            @Override
            public boolean isLoggable(LogRecord record) {
                return !closed && record != null && record.getLevel().intValue() >= Level.ALL.intValue();
            }
        };

        SimpleDateFormat dateFormatter = new SimpleDateFormat("HH:mm:ss");
        SimpleDateFormat dateFormatterFile = new SimpleDateFormat("HH:mm:ss.SSS");
        stdoutHandler.setFormatter(new Formatter() {
            @Override
            public String format(LogRecord record) {
                return formatLog(record, dateFormatter, true);
            }
        });
        Logger.addHandler(stdoutHandler);

        try {
            File logFolder = new File(System.getProperty("user.dir") + "\\logs");
            if (!logFolder.exists()) {
                Files.createDirectory(Path.of(System.getProperty("user.dir") + "\\logs"));
            }
            File logFileLatest = new File(System.getProperty("user.dir") + "\\logs\\debug.log");
            if (logFileLatest.exists()) {
                String extension = ".log" + archive_extension.getValue();
                String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

                try {
                    Path compressedOldLogPath = getNextAvailableFilePath(logFolder.toPath(), datePrefix, extension);

                    try (ZipFile zipFile = new ZipFile(compressedOldLogPath.toFile())) {
                        ZipParameters parameters = new ZipParameters();
                        parameters.setCompressionMethod(CompressionMethod.DEFLATE);
                        parameters.setCompressionLevel(CompressionLevel.NORMAL);
                        parameters.setFileNameInZip(compressedOldLogPath.getFileName().toString().replace(extension, ".log"));

                        zipFile.addFile(logFileLatest, parameters);
                    }
                } catch (Throwable e) {
                    System.exit(1);
                }
            }
            fileHandler = new FileHandler(
                    logFileLatest.getAbsolutePath(), false);
            fileHandler.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord record) {
                    return formatLog(record, dateFormatterFile, false);
                }
            });
            Logger.addHandler(fileHandler);
        } catch (IOException e) {
            Logger.log(Level.SEVERE, "Error while logging", e);
        }
    }

    static {
        Logger.setLevel(Level.FINEST);
        Logger.setUseParentHandlers(false);
        Runtime.getRuntime().addShutdownHook(new Thread(LOG::close, "LOG-shutdown"));
    }

    /**
     * Private constructor to prevent instantiation of this utility class.
     * This class contains only static methods and should not be instantiated.
     */
    private LOG() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
