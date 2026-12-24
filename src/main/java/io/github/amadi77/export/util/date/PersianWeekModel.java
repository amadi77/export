package io.github.amadi77.export.util.date;

import lombok.Data;

import java.time.DayOfWeek;
import java.time.LocalDate;

@Data
public class PersianWeekModel {

    private LocalDate start;
    private LocalDate end;

    public PersianWeekModel() {
        this(LocalDate.now());
    }

    public PersianWeekModel(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        int diff = getDayDifferenceFromBeginningOfWeek(dayOfWeek);
        this.start = date.minusDays(diff);
        this.end = this.start.plusDays(6);
    }

    public void plusWeek() {
        this.start = this.start.plusDays(7);
        this.end = this.end.plusDays(7);
    }

    public void minusWeek() {
        this.start = this.start.minusDays(7);
        this.end = this.end.minusDays(7);
    }

    private static int getDayDifferenceFromBeginningOfWeek(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case SATURDAY -> 0;
            case SUNDAY -> 1;
            case MONDAY -> 2;
            case TUESDAY -> 3;
            case WEDNESDAY -> 4;
            case THURSDAY -> 5;
            case FRIDAY -> 6;
        };
    }
}
