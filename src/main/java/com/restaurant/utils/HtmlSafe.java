package com.restaurant.utils;

/**
 * Escapes text before it is placed in Swing HTML labels.
 */
public final class HtmlSafe {
    private HtmlSafe() {
    }

    public static String text(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
