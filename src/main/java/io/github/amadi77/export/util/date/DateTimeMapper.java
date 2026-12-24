package io.github.amadi77.export.util.date;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.regex.Pattern;

public final class DateTimeMapper {

    private DateTimeMapper() {
    }

    public static LocalDateTime convertPersianDateStrToLocalDateTimeWithDelimiter(String pdate, String delimiter) {
        LocalDate date = convertPersianDateStrToLocalDateWithDelimiter(pdate, delimiter);
        return date != null ? date.atStartOfDay() : null;
    }

    public static LocalDate convertPersianDateStrToLocalDateWithDelimiter(String pdate, String delimiter) {
        if (Objects.isNull(pdate) || pdate.isBlank()) {
            return null;
        }
        if (Objects.isNull(delimiter) || delimiter.isEmpty()) {
            throw new IllegalArgumentException("Delimiter must not be null or empty");
        }
        String[] parts = pdate.trim().split(Pattern.quote(delimiter));
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid Persian date format: " + pdate);
        }
        CalendarTool ca = new CalendarTool();
        ca.setIranianDate(
                parsePart(parts[0], pdate),
                parsePart(parts[1], pdate),
                parsePart(parts[2], pdate)
        );
        return LocalDate.of(ca.getGregorianYear(), ca.getGregorianMonth(), ca.getGregorianDay());
    }

    public static String convertLocalDateTimeToPersianDateStr(LocalDateTime localDateTime) {
        if (Objects.isNull(localDateTime)) {
            return null;
        }
        CalendarTool ca = new CalendarTool();
        ca.setGregorianDate(localDateTime.getYear(), localDateTime.getMonthValue(), localDateTime.getDayOfMonth());
        return ca.getIranianDate();
    }

    public static String convertLocalDateTimeToPersianDateStrWithDelimiter(LocalDateTime localDateTime, String delimiter) {
        if (Objects.isNull(localDateTime)) {
            return null;
        }
        CalendarTool ca = new CalendarTool();
        ca.setGregorianDate(localDateTime.getYear(), localDateTime.getMonthValue(), localDateTime.getDayOfMonth());
        return ca.getIranianDateWithDelimiter(delimiter);
    }

    public static String convertLocalDateToPersianDateStrWithDelimiter(LocalDate localDate, String delimiter) {
        if (Objects.isNull(localDate)) {
            return null;
        }
        CalendarTool ca = new CalendarTool();
        ca.setGregorianDate(localDate.getYear(), localDate.getMonthValue(), localDate.getDayOfMonth());
        return ca.getIranianDateWithDelimiter(delimiter);
    }

    private static int parsePart(String part, String originalInput) {
        try {
            return Integer.parseInt(part.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid Persian date value: " + originalInput, e);
        }
    }
}
