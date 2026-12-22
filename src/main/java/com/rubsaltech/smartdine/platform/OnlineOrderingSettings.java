package com.rubsaltech.smartdine.platform;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * BO-11: typed view over {@link Branch#getOnlineSettings()} (stored as JSON). Missing keys fall
 * back to the defaults below, so branches created before these settings existed keep taking
 * online orders exactly as before.
 *
 * <p>Keys: enabled, pickupEnabled, deliveryEnabled, autoAccept (booleans); minimumOrderMinor
 * (long, delivery only); prepTime (label such as "20-30"); operatingHours (list of
 * {day: MONDAY.., open: "HH:mm", close: "HH:mm", closed: bool}); messages (map of texts).
 */
public final class OnlineOrderingSettings {

    private OnlineOrderingSettings() {
    }

    public static Map<String, Object> defaults() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("enabled", true);
        d.put("pickupEnabled", true);
        d.put("deliveryEnabled", true);
        d.put("autoAccept", false);
        d.put("minimumOrderMinor", 0L);
        d.put("prepTime", "20-30");
        List<Map<String, Object>> hours = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            Map<String, Object> h = new LinkedHashMap<>();
            h.put("day", day.name());
            h.put("open", "12:00");
            h.put("close", "23:00");
            h.put("closed", false);
            hours.add(h);
        }
        d.put("operatingHours", hours);
        Map<String, Object> messages = new LinkedHashMap<>();
        messages.put("welcome", "");
        messages.put("closed", "We are currently closed for online orders.");
        messages.put("confirmation", "Thank you! Your order has been received.");
        d.put("messages", messages);
        // Operating hours are only enforced once an owner has saved them (see isOpenAt).
        d.put("enforceHours", false);
        return d;
    }

    /** Stored values layered over the defaults. */
    public static Map<String, Object> effective(Branch branch) {
        Map<String, Object> merged = defaults();
        if (branch.getOnlineSettings() != null) {
            merged.putAll(branch.getOnlineSettings());
        }
        return merged;
    }

    public static boolean bool(Map<String, Object> s, String key) {
        Object v = s.get(key);
        return v instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(v));
    }

    public static long number(Map<String, Object> s, String key) {
        Object v = s.get(key);
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public static String message(Map<String, Object> s, String key, String fallback) {
        if (s.get("messages") instanceof Map<?, ?> m && m.get(key) instanceof String text && !text.isBlank()) {
            return text;
        }
        return fallback;
    }

    /** True when hours are not enforced, or "now" in the branch timezone falls inside today's hours. */
    public static boolean isOpenAt(Map<String, Object> s, String timezone, ZonedDateTime nowUtc) {
        if (!bool(s, "enforceHours") || !(s.get("operatingHours") instanceof List<?> hours)) {
            return true;
        }
        ZonedDateTime local = nowUtc.withZoneSameInstant(ZoneId.of(timezone));
        String today = local.getDayOfWeek().name();
        for (Object o : hours) {
            if (!(o instanceof Map<?, ?> h) || !today.equals(String.valueOf(h.get("day")).toUpperCase(Locale.ROOT))) {
                continue;
            }
            if (Boolean.TRUE.equals(h.get("closed"))) {
                return false;
            }
            try {
                LocalTime open = LocalTime.parse(String.valueOf(h.get("open")));
                LocalTime close = LocalTime.parse(String.valueOf(h.get("close")));
                LocalTime t = local.toLocalTime();
                // Close before open means the window runs past midnight (e.g. 18:00-02:00).
                return close.isAfter(open)
                        ? !t.isBefore(open) && t.isBefore(close)
                        : !t.isBefore(open) || t.isBefore(close);
            } catch (DateTimeParseException e) {
                return true;
            }
        }
        return true;
    }

    /**
     * Today's opening window in the branch timezone as {open, close, closed}, or null when the
     * owner hasn't switched on opening hours (then the branch takes orders whenever it is open).
     */
    public static Map<String, Object> todayHours(Map<String, Object> s, String timezone, ZonedDateTime nowUtc) {
        if (!bool(s, "enforceHours") || !(s.get("operatingHours") instanceof List<?> hours)) {
            return null;
        }
        String today = nowUtc.withZoneSameInstant(ZoneId.of(timezone)).getDayOfWeek().name();
        for (Object o : hours) {
            if (o instanceof Map<?, ?> h && today.equals(String.valueOf(h.get("day")).toUpperCase(Locale.ROOT))) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("open", String.valueOf(h.get("open")));
                out.put("close", String.valueOf(h.get("close")));
                out.put("closed", Boolean.TRUE.equals(h.get("closed")));
                return out;
            }
        }
        return null;
    }
}
