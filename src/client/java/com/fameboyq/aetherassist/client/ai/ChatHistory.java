package com.fameboyq.aetherassist.client.ai;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ChatHistory {
    public enum Role {
        USER, ASSISTANT, SYSTEM
    }

    public record Entry(Role role, String content, String time) {}

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<Entry> ENTRIES = Collections.synchronizedList(new ArrayList<>());

    private ChatHistory() {}

    public static void add(Role role, String content) {
        String now = LocalTime.now().format(FMT);
        ENTRIES.add(new Entry(role, content, now));
        while (ENTRIES.size() > 60) {
            ENTRIES.removeFirst();
        }
    }

    public static List<Entry> snapshot() {
        synchronized (ENTRIES) {
            return new ArrayList<>(ENTRIES);
        }
    }

    public static List<Entry> recentForApi(int maxCount) {
        synchronized (ENTRIES) {
            List<Entry> filtered = new ArrayList<>();
            for (Entry e : ENTRIES) {
                if (e.role() == Role.USER || e.role() == Role.ASSISTANT) {
                    filtered.add(e);
                }
            }
            if (filtered.size() <= maxCount) {
                return filtered;
            }
            return new ArrayList<>(filtered.subList(filtered.size() - maxCount, filtered.size()));
        }
    }

    public static void clear() {
        ENTRIES.clear();
    }
}
