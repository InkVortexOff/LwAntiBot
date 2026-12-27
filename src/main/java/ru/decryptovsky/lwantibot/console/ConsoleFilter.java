package ru.decryptovsky.lwantibot.console;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import ru.decryptovsky.lwantibot.core.SpamMatcher;

import java.util.List;
import java.util.function.Supplier;

public final class ConsoleFilter implements AutoCloseable {

    private final SpamMatcher matcher = new SpamMatcher();
    private final Supplier<List<String>> patterns;
    private final SpamFilter filter = new SpamFilter();
    private volatile boolean active = true;
    private Logger logger;

    public ConsoleFilter(Supplier<List<String>> patterns) {
        this.patterns = patterns;
    }

    public boolean install() {
        try {
            logger = (Logger) LogManager.getRootLogger();
            logger.addFilter(filter);
            return true;
        } catch (Throwable throwable) {
            logger = null;
            return false;
        }
    }

    @Override
    public void close() {
        active = false;
        logger = null;
    }

    private final class SpamFilter extends AbstractFilter {
        @Override
        public Result filter(LogEvent event) {
            if (!active) {
                return Result.NEUTRAL;
            }

            if (event == null || event.getMessage() == null) {
                return Result.NEUTRAL;
            }

            if (event.getLevel().intLevel() > Level.INFO.intLevel()) {
                return Result.NEUTRAL;
            }

            if (matcher.matches(event.getMessage().getFormattedMessage(), patterns.get())) {
                return Result.DENY;
            }

            return Result.NEUTRAL;
        }
    }
}
