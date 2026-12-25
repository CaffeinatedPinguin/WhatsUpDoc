package dev.whatsupdoc.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/** The two directions of the port notation: {@code 22} and {@code 8000-8010}. */
public final class PortRanges {

    static final int MAX_PORTS = 1024;

    private static final int HIGHEST_PORT = 65_535;

    private static final Pattern RANGE = Pattern.compile("\\s*(\\d{1,5})\\s*(?:-\\s*(\\d{1,5})\\s*)?");

    private PortRanges() {}

    static List<Integer> parse(List<String> entries) {
        NavigableSet<Integer> ports = new TreeSet<>();
        entries.forEach(entry -> addRange(entry, ports));
        boolean tooMany = ports.size() > MAX_PORTS;
        SettingsRules.require(!tooMany, "a port check covers at most " + MAX_PORTS + " ports");
        return List.copyOf(ports);
    }

    private static void addRange(String entry, NavigableSet<Integer> ports) {
        Matcher matcher = RANGE.matcher(entry);
        SettingsRules.require(matcher.matches(), "'" + entry + "' is not a port or a port range");
        int first = Integer.parseInt(matcher.group(1));
        String end = matcher.group(2);
        int last = end == null ? first : Integer.parseInt(end);
        boolean valid = first >= 1 && first <= last && last <= HIGHEST_PORT;
        SettingsRules.require(valid, "'" + entry + "' is outside 1-" + HIGHEST_PORT + " or reversed");
        boolean tooMany = last - first >= MAX_PORTS;
        SettingsRules.require(!tooMany, "a port check covers at most " + MAX_PORTS + " ports");
        IntStream.rangeClosed(first, last).forEach(ports::add);
    }

    /** Writes sorted port numbers back as short ranges, for messages. */
    public static String format(List<Integer> sortedPorts) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        for (int index = 1; index <= sortedPorts.size(); index++) {
            if (index < sortedPorts.size() && sortedPorts.get(index) == sortedPorts.get(index - 1) + 1) {
                continue;
            }
            int first = sortedPorts.get(start);
            int last = sortedPorts.get(index - 1);
            parts.add(first == last ? String.valueOf(first) : first + "-" + last);
            start = index;
        }
        return String.join(", ", parts);
    }
}
