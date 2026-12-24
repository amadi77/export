package io.github.amadi77.export.util.date;

import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

/**
 * Converts Iranian (Jalali), Julian, and Gregorian dates to each other.
 */
public class CalendarTool {

    private int irYear;
    private int irMonth;
    private int irDay;
    private int gYear;
    private int gMonth;
    private int gDay;
    private int juYear;
    private int juMonth;
    private int juDay;
    private int leap;
    private int jdn;
    private int march;
    private int myHour;
    private int myMinutes;
    private int mySeconds;

    public CalendarTool() {
        Calendar calendar = new GregorianCalendar();
        setGregorianDate(calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));

        myHour = calendar.get(Calendar.HOUR_OF_DAY);
        myMinutes = calendar.get(Calendar.MINUTE);
        mySeconds = calendar.get(Calendar.SECOND);
    }

    public CalendarTool(Date dt) {
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(dt);
        setGregorianDate(calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));

        myHour = calendar.get(Calendar.HOUR_OF_DAY);
        myMinutes = calendar.get(Calendar.MINUTE);
        mySeconds = calendar.get(Calendar.SECOND);
    }

    public CalendarTool(Timestamp dt) {
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(dt);
        setGregorianDate(calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));

        myHour = calendar.get(Calendar.HOUR_OF_DAY);
        myMinutes = calendar.get(Calendar.MINUTE);
        mySeconds = calendar.get(Calendar.SECOND);
    }

    public CalendarTool(int year, int month, int day) {
        setGregorianDate(year, month, day);
    }

    public int getIranianYear() {
        return irYear;
    }

    public int getIranianMonth() {
        return irMonth;
    }

    public int getIranianDay() {
        return irDay;
    }

    public int getMyHour() {
        return myHour;
    }

    public int getMyMinutes() {
        return myMinutes;
    }

    public int getMySeconds() {
        return mySeconds;
    }

    public int getGregorianYear() {
        return gYear;
    }

    public int getGregorianMonth() {
        return gMonth;
    }

    public int getGregorianDay() {
        return gDay;
    }

    public int getJulianYear() {
        return juYear;
    }

    public int getJulianMonth() {
        return juMonth;
    }

    public int getJulianDay() {
        return juDay;
    }

    public String getIranianDate() {
        return irYear + "/" + String.format("%02d", irMonth) + "/" + String.format("%02d", irDay);
    }

    public String getIranianDateWithDelimiter(String delimiter) {
        return irYear + delimiter + String.format("%02d", irMonth) + delimiter + String.format("%02d", irDay);
    }

    public String getGregorianDate() {
        return gYear + "/" + gMonth + "/" + gDay;
    }

    public String getGregorianDate2() {
        return gYear + "-" + gMonth + "-" + gDay;
    }

    public String getJulianDate() {
        return juYear + "/" + juMonth + "/" + juDay;
    }

    public int getDayOfWeek() {
        return jdn % 7;
    }

    public void setIranianDate(int year, int month, int day) {
        irYear = year;
        irMonth = month;
        irDay = day;
        jdn = iranianDateToJDN();
        jdnToIranian();
        jdnToJulian();
        jdnToGregorian();
    }

    public void setGregorianDate(int year, int month, int day) {
        gYear = year;
        gMonth = month;
        gDay = day;
        jdn = gregorianDateToJDN(year, month, day);
        jdnToIranian();
        jdnToJulian();
        jdnToGregorian();
    }

    private void iranianCalendar() {
        int[] breaks = {-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
                1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178};
        int jm, n, leapJ, leapG, jp, j, jump;
        gYear = irYear + 621;
        leapJ = -14;
        jp = breaks[0];
        j = 1;
        do {
            jm = breaks[j];
            jump = jm - jp;
            if (irYear >= jm) {
                leapJ += (jump / 33 * 8 + (jump % 33) / 4);
                jp = jm;
            }
            j++;
        } while ((j < 20) && (irYear >= jm));
        n = irYear - jp;
        leapJ += (n / 33 * 8 + ((n % 33) + 3) / 4);
        if (((jump % 33) == 4) && ((jump - n) == 4)) {
            leapJ++;
        }
        leapG = gYear / 4 - ((gYear / 100 + 1) * 3 / 4) - 150;
        march = 20 + leapJ - leapG;
        if ((jump - n) < 6) {
            n = n - jump + ((jump + 4) / 33 * 33);
        }
        leap = (((n + 1) % 33) - 1) % 4;
        if (leap == -1) {
            leap = 4;
        }
    }

    private int iranianDateToJDN() {
        iranianCalendar();
        return gregorianDateToJDN(gYear, 3, march) + (irMonth - 1) * 31 - irMonth / 7 * (irMonth - 7) + irDay - 1;
    }

    private void jdnToIranian() {
        jdnToGregorian();
        irYear = gYear - 621;
        iranianCalendar();
        int jdn1F = gregorianDateToJDN(gYear, 3, march);
        int k = jdn - jdn1F;
        if (k >= 0) {
            if (k <= 185) {
                irMonth = 1 + k / 31;
                irDay = (k % 31) + 1;
                return;
            } else {
                k -= 186;
            }
        } else {
            irYear--;
            k += 179;
            if (leap == 1) {
                k++;
            }
        }
        irMonth = 7 + k / 30;
        irDay = (k % 30) + 1;
    }

    private void jdnToJulian() {
        int j = 4 * jdn + 139361631;
        int i = ((j % 1461) / 4) * 5 + 308;
        juDay = (i % 153) / 5 + 1;
        juMonth = ((i / 153) % 12) + 1;
        juYear = j / 1461 - 100100 + (8 - juMonth) / 6;
    }

    private int gregorianDateToJDN(int year, int month, int day) {
        int value = (year + (month - 8) / 6 + 100100) * 1461 / 4
                + (153 * ((month + 9) % 12) + 2) / 5 + day - 34840408;
        value = value - (year + 100100 + (month - 8) / 6) / 100 * 3 / 4 + 752;
        return value;
    }

    private void jdnToGregorian() {
        int j = 4 * jdn + 139361631;
        j = j + (((((4 * jdn + 183187720) / 146097) * 3) / 4) * 4 - 3908);
        int i = ((j % 1461) / 4) * 5 + 308;
        gDay = (i % 153) / 5 + 1;
        gMonth = ((i / 153) % 12) + 1;
        gYear = j / 1461 - 100100 + (8 - gMonth) / 6;
    }
}
