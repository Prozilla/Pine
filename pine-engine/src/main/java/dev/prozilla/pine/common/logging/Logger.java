package dev.prozilla.pine.common.logging;

import dev.prozilla.pine.common.logging.handler.LogHandler;
import dev.prozilla.pine.common.logging.handler.StandardErrorLogHandler;
import dev.prozilla.pine.common.logging.handler.StandardOutputLogHandler;
import dev.prozilla.pine.common.system.Ansi;
import dev.prozilla.pine.common.system.PathUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.StringJoiner;

/**
 * Represents the main access points for logging.
 * Manages different log levels, each with their own log handler, and formats logs.
 */
public class Logger implements LogHandler {
	
	// Formatting options
	protected boolean enabled;
	protected String prefix;
	protected boolean enableAnsi;
	protected boolean enableTimestamps;
	
	// Handlers
	protected LogHandler outputLogHandler;
	protected LogHandler warningLogHandler;
	protected LogHandler errorLogHandler;
	
	/**
	 * The global system logger for writing things to the console.
	 * Equivalent of {@link System#out} and {@link System#err}.
	 */
	public static final Logger system = new Logger(new StandardOutputLogHandler(), new StandardErrorLogHandler(), new StandardOutputLogHandler())
		.setPrefix(formatBadge("system", Ansi.PURPLE));
	
	/**
	 * Creates a logger without any log handlers.
	 */
	public Logger() {
		this(null);
	}
	
	/**
	 * Creates a logger with an output log handler.
	 */
	public Logger(LogHandler outputLogHandler) {
		this(outputLogHandler, null);
	}
	
	
	/**
	 * Creates a logger with an output and error log handler.
	 */
	public Logger(LogHandler outputLogHandler, LogHandler errorLogHandler) {
		this(outputLogHandler, errorLogHandler, null);
	}
	
	/**
	 * Creates a logger with an output, error and warning log handler.
	 */
	public Logger(LogHandler outputLogHandler, LogHandler errorLogHandler, LogHandler warningLogHandler) {
		this.outputLogHandler = outputLogHandler;
		this.errorLogHandler = errorLogHandler;
		this.warningLogHandler = warningLogHandler;
		
		enabled = outputLogHandler != null || errorLogHandler != null || warningLogHandler != null;
		enableAnsi = true;
	}
	
	/**
	 * Logs an error message and a stack trace.
	 */
	public void error(String message, Throwable throwable) {
		error(message);
		if (throwable != null) {
			trace(throwable);
		}
	}
	
	/**
	 * Logs the stack trace of a throwable.
	 */
	public void trace(Throwable throwable) {
		if (!isErrorActive()) {
			return;
		}
		
		// Print cause
		if (throwable.getCause() != null) {
			trace(throwable.getCause());
		}
		
		// Print stack trace
		StringBuilder stringBuilder = new StringBuilder(throwable.toString());
		StackTraceElement[] trace = throwable.getStackTrace();
		for (StackTraceElement traceElement : trace) {
			stringBuilder.append(Ansi.red("\n\tat " + traceElement));
		}
		error(stringBuilder.toString());
	}
	
	/**
	 * Logs an error message.
	 */
	public void error(String message) {
		if (!isErrorActive()) {
			return;
		}
		errorLogHandler.log(applyFormat(Ansi.red(formatBadge("error") + message)));
	}
	
	/**
	 * Logs a warning message.
	 */
	public void warn(String message) {
		if (!isWarningActive()) {
			return;
		}
		warningLogHandler.log(applyFormat(Ansi.yellow(formatBadge("warning") + message)));
	}
	
	public void logPath(String filePath) {
		log(formatPath(filePath));
	}
	
	public void logPath(String label, String filePath) {
		logf("%s: %s", label, formatPath(filePath));
	}
	
	public void logHeader(String header) {
		log(Logger.formatHeader(header));
	}
	
	public <E> void logArray(E[] array) {
		logArray(array, "Array");
	}
	
	public <E> void logArray(E[] array, String label) {
		logCollection(List.of(array), label);
	}
	
	public void logCollection(Collection<?> collection) {
		logCollection(collection, "Collection");
	}
	
	public void logCollection(Collection<?> list, String label) {
		logf("%s: %s", label, formatCollection(list));
	}
	
	/**
	 * Logs the current time.
	 */
	public void timestamp(String label) {
		logf("%s: %s ", label, createTimestamp());
	}
	
	/**
	 * Logs the current time.
	 */
	public void timestamp() {
		log(createTimestamp());
	}
	
	@Override
	public void log() {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log();
	}
	
	@Override
	public void log(boolean x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(char x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(int x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(long x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(float x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(double x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(char[] x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void log(Object x) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(x);
	}
	
	@Override
	public void logf(String format, Object... args) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.logf(applyFormat(format), args);
	}
	
	/**
	 * Logs plain text without applying the logger's format.
	 * @param text The text to log
	 */
	public void text(String text) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(text);
	}
	
	@Override
	public void log(String text) {
		if (!isOutputActive()) {
			return;
		}
		outputLogHandler.log(applyFormat(text));
	}
	
	private String applyFormat(String text) {
		// Add prefix
		if (prefix != null) {
			text = prefix + text;
		}
		
		if (enableTimestamps) {
			text = formatBadge(createTimestamp()) + text;
		}
		
		// Strip ANSI, if ANSI is disabled
		if (!enableAnsi) {
			text = Ansi.strip(text);
		}
		
		return text;
	}
	
	/**
	 * Creates a timestamp.
	 */
	protected String createTimestamp() {
		return LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME);
	}
	
	protected boolean isOutputActive() {
		return enabled && outputLogHandler != null;
	}
	
	protected boolean isErrorActive() {
		return enabled && errorLogHandler != null;
	}
	
	protected boolean isWarningActive() {
		return enabled && warningLogHandler != null;
	}
	
	/**
	 * Redirects logs from one log level to another.
	 * @param from Log level to redirect logs from
	 * @param to Log level to redirect logs to
	 * @return This logger.
	 */
	public Logger redirect(LogLevel from, LogLevel to) {
		LogHandler handler = switch (to) {
			case OUTPUT -> outputLogHandler;
			case ERROR -> errorLogHandler;
			case WARN -> warningLogHandler;
		};
		
		switch (from) {
			case OUTPUT -> outputLogHandler = handler;
			case ERROR -> errorLogHandler = handler;
			case WARN -> warningLogHandler = handler;
		}
		
		return this;
	}
	
	/**
	 * Enables or disables this logger.
	 * @param enabled If <code>true</code>, the logger will be enabled.
	 * @return This logger.
	 */
	public Logger setEnabled(boolean enabled) {
		this.enabled = enabled;
		return this;
	}
	
	/**
	 * Sets the prefix of this logger.
	 * @param prefix Prefix to add to all logged strings.
	 * @return This logger.
	 */
	public Logger setPrefix(String prefix) {
		this.prefix = prefix;
		return this;
	}
	
	/**
	 * Sets the log handler for the output log level.
	 * @param outputLogHandler The log handler
	 * @return This logger.
	 */
	public Logger setOutputHandler(LogHandler outputLogHandler) {
		this.outputLogHandler = outputLogHandler;
		return this;
	}
	
	/**
	 * Sets the log handler for the error log level.
	 * @param errorLogHandler The log handler
	 * @return This logger.
	 */
	public Logger setErrorHandler(LogHandler errorLogHandler) {
		this.errorLogHandler = errorLogHandler;
		return this;
	}
	
	/**
	 * Sets the log handler for the warning log level.
	 * @param warningLogHandler The log handler
	 * @return This logger.
	 */
	public Logger setWarningHandler(LogHandler warningLogHandler) {
		this.warningLogHandler = warningLogHandler;
		return this;
	}
	
	/**
	 * Enables ANSI escape sequences in logs.
	 * @return This logger.
	 * @see #setAnsiEnabled(boolean) 
	 */
	public Logger enableAnsi() {
		return setAnsiEnabled(true);
	}
	
	/**
	 * Disables ANSI escape sequences in logs.
	 * @return This logger.
	 * @see #setAnsiEnabled(boolean)
	 */
	public Logger disableAnsi() {
		return setAnsiEnabled(false);
	}
	
	/**
	 * Enables/disables ANSI escape sequences in logs.
	 * @return This logger.
	 * @see Ansi
	 */
	public Logger setAnsiEnabled(boolean ansiEnabled) {
		enableAnsi = ansiEnabled;
		return this;
	}
	
	/**
	 * Enables/disables log timestamps.
	 * @return This logger.
	 */
	public Logger setTimestampsEnabled(boolean timestampsEnabled) {
		enableTimestamps = timestampsEnabled;
		return this;
	}
	
	public static String formatPath(String path) {
		return PathUtils.createLink(path);
	}
	
	public static String formatBadge(String label) {
		return formatBadge(label, null);
	}
	
	public static String formatBadge(String label, String color) {
		if (color != null) {
			return String.format("%s[%S]%s ", color, label, Ansi.RESET);
		} else {
			return String.format("[%S] ", label);
		}
	}
	
	public static String formatHeader(String header) {
		return String.format("--- %s ---", header);
	}
	
	public static String formatCollection(Collection<?> collection) {
		if (collection.isEmpty()) {
			return "[]";
		} else if (collection.size() == 1) {
			return String.format("[%s]", collection.iterator().next());
		} else {
			StringJoiner stringJoiner = new StringJoiner(",\n");
			for (Object object : collection) {
				stringJoiner.add("\t" + object.toString());
			}
			return String.format("[%n%s%n]", stringJoiner);
		}
	}
	
}
