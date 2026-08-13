package com.restaurant.views.common;

import java.awt.Color;
import java.awt.Font;

public final class UITheme {
    public static final Color SIDEBAR = new Color(0x0B1220);
    public static final Color SIDEBAR_HOVER = new Color(0x162033);
    public static final Color SIDEBAR_ACTIVE = new Color(0x1E3A5F);
    public static final Color ACCENT = new Color(0xE8A317);
    public static final Color ACCENT_DARK = new Color(0xC4890F);
    public static final Color CONTENT_BG = new Color(0xF3F5F8);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1A2332);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color LINE = new Color(0xE5E7EB);
    public static final Color SUCCESS = new Color(0x059669);
    public static final Color SUCCESS_SOFT = new Color(0xD1FAE5);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color WARNING_SOFT = new Color(0xFEF3C7);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color DANGER_SOFT = new Color(0xFEE2E2);
    public static final Color INFO = new Color(0x2563EB);
    public static final Color INFO_SOFT = new Color(0xDBEAFE);
    public static final Color TABLE_AVAILABLE = new Color(0x059669);
    public static final Color TABLE_OCCUPIED = new Color(0xDC2626);
    public static final Color TABLE_RESERVED = new Color(0x2563EB);
    public static final Color TABLE_CLEANING = new Color(0x6B7280);

    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font HEADING = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font MONO = new Font("Consolas", Font.PLAIN, 13);

    private UITheme() {
    }

    public static Color statusColor(String status) {
        if (status == null) {
            return MUTED;
        }
        return switch (status) {
            case "Available" -> TABLE_AVAILABLE;
            case "Occupied" -> TABLE_OCCUPIED;
            case "Reserved" -> TABLE_RESERVED;
            case "Cleaning" -> TABLE_CLEANING;
            case "Pending" -> WARNING;
            case "Preparing" -> INFO;
            case "Ready" -> SUCCESS;
            case "Completed" -> SUCCESS;
            case "Cancelled" -> DANGER;
            default -> MUTED;
        };
    }
}
