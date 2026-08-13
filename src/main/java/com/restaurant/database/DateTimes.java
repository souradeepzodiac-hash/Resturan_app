package com.restaurant.database;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class DateTimes {
    private DateTimes() {
    }

    public static Timestamp toTimestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    public static Timestamp toTimestamp(LocalDate value) {
        return value == null ? null : Timestamp.valueOf(value.atStartOfDay());
    }

    public static LocalDateTime toLocalDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    public static LocalDate toLocalDate(Timestamp value) {
        return value == null ? null : value.toLocalDateTime().toLocalDate();
    }
}
