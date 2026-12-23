package com.example.campusleave.util;

import com.example.campusleave.entity.Course;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public final class CourseTimeUtil {

    private CourseTimeUtil() {
    }

    public static LocalTime sectionStart(int section) {
        return switch (section) {
            case 1 -> LocalTime.of(8, 0);
            case 2 -> LocalTime.of(8, 55);
            case 3 -> LocalTime.of(10, 0);
            case 4 -> LocalTime.of(10, 55);
            case 5 -> LocalTime.of(14, 0);
            case 6 -> LocalTime.of(14, 55);
            case 7 -> LocalTime.of(16, 0);
            case 8 -> LocalTime.of(16, 55);
            case 9 -> LocalTime.of(19, 0);
            default -> LocalTime.of(19, 55);
        };
    }

    public static LocalTime sectionEnd(int section) {
        return switch (section) {
            case 1 -> LocalTime.of(8, 45);
            case 2 -> LocalTime.of(9, 40);
            case 3 -> LocalTime.of(10, 45);
            case 4 -> LocalTime.of(11, 40);
            case 5 -> LocalTime.of(14, 45);
            case 6 -> LocalTime.of(15, 40);
            case 7 -> LocalTime.of(16, 45);
            case 8 -> LocalTime.of(17, 40);
            case 9 -> LocalTime.of(19, 45);
            default -> LocalTime.of(20, 40);
        };
    }

    public static int weekOf(LocalDate date, LocalDate semesterStart) {
        long days = ChronoUnit.DAYS.between(semesterStart, date);
        if (days < 0) {
            return 0;
        }
        return (int) (days / 7) + 1;
    }

    /**
     * 判断某节课是否与请假时间重叠，返回第一个重叠的上课日期。
     */
    public static Optional<LocalDate> matchDate(Course course, LocalDateTime leaveStart,
                                                LocalDateTime leaveEnd, LocalDate semesterStart) {
        if (course.getWeekday() == null || course.getStartSection() == null
                || course.getEndSection() == null || leaveStart == null || leaveEnd == null) {
            return Optional.empty();
        }
        LocalDate date = leaveStart.toLocalDate();
        LocalDate endDate = leaveEnd.toLocalDate();
        while (!date.isAfter(endDate)) {
            if (date.getDayOfWeek().getValue() == course.getWeekday()) {
                int week = weekOf(date, semesterStart);
                int startWeek = course.getStartWeek() == null ? 1 : course.getStartWeek();
                int endWeek = course.getEndWeek() == null ? 20 : course.getEndWeek();
                if (week >= startWeek && week <= endWeek) {
                    LocalDateTime courseStart = LocalDateTime.of(date, sectionStart(course.getStartSection()));
                    LocalDateTime courseEnd = LocalDateTime.of(date, sectionEnd(course.getEndSection()));
                    if (leaveStart.isBefore(courseEnd) && leaveEnd.isAfter(courseStart)) {
                        return Optional.of(date);
                    }
                }
            }
            date = date.plusDays(1);
        }
        return Optional.empty();
    }
}
