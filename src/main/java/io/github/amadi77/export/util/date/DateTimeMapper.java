package io.github.amadi77.export.util.date;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Objects;

public final class DateTimeMapper {

    private static final ZoneId TEHRAN_ZONE = ZoneId.of("Asia/Tehran");

    private DateTimeMapper() {
    }

    public static LocalDateTime convertPersianDateStrToLocalDateTimeWithDelimiter(String pdate, String delimiter) {
        if (Objects.isNull(pdate) || pdate.isBlank()) {
            return null;
        }
        CalendarTool ca = new CalendarTool();
        String[] parts = pdate.split(delimiter);
        ca.setIranianDate(parseInt(parts[0]), parseInt(parts[1]), parseInt(parts[2]));
        return Instant.ofEpochMilli(parseDate(ca.getGregorianDate2()).getTime())
                .atZone(TEHRAN_ZONE)
                .toLocalDateTime();
    }

    public static LocalDate convertPersianDateStrToLocalDateWithDelimiter(String pdate, String delimiter) {
        if (Objects.isNull(pdate) || pdate.isBlank()) {
            return null;
        }
        CalendarTool ca = new CalendarTool();
        String[] parts = pdate.split(delimiter);
        ca.setIranianDate(parseInt(parts[0]), parseInt(parts[1]), parseInt(parts[2]));
        return Instant.ofEpochMilli(parseDate(ca.getGregorianDate2()).getTime())
                .atZone(TEHRAN_ZONE)
                .toLocalDate();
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

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private static Date parseDate(String str) {
        SimpleDateFormat pd = new SimpleDateFormat("yyyy-MM-dd");
        try {
            return pd.parse(str);
        } catch (Exception ignored) {
            return new Date();
        }
    }
}
