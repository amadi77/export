package io.github.amadi77.export.util.date;

import java.time.DayOfWeek;
import java.time.LocalDate;

public final class PersianDateUtil {

    private PersianDateUtil() {
    }

    public static int getPersianDayOfWeek(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return switch (dayOfWeek) {
            case SATURDAY -> 1;
            case SUNDAY -> 2;
            case MONDAY -> 3;
            case TUESDAY -> 4;
            case WEDNESDAY -> 5;
            case THURSDAY -> 6;
            case FRIDAY -> 7;
        };
    }

    public static LocalDate getNextWeekLocalDatesFromPersianDayOfWeek(LocalDate date, int persianDayOfWeek) {
        PersianWeekModel persianWeekModel = new PersianWeekModel(date);
        persianWeekModel.plusWeek();
        return persianWeekModel.getStart().plusDays(persianDayOfWeek - 1L);
    }

    public static LocalDate getCurrentWeekLocalDatesFromPersianDayOfWeek(LocalDate date, int persianDayOfWeek) {
        PersianWeekModel persianWeekModel = new PersianWeekModel(date);
        return persianWeekModel.getStart().plusDays(persianDayOfWeek - 1L);
    }

    public static String getPersianDayOfWeekString(Integer persianDayOfWeek) {
        if (persianDayOfWeek == null) {
            return "";
        }
        return switch (persianDayOfWeek) {
            case 1 -> "شنبه";
            case 2 -> "یک\u200cشنبه";
            case 3 -> "دوشنبه";
            case 4 -> "سه\u200cشنبه";
            case 5 -> "چهارشنبه";
            case 6 -> "پنج\u200cشنبه";
            case 7 -> "جمعه";
            default -> "";
        };
    }
}
