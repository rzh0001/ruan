package com.ruanzh.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Quartz 6/7 位 cron 表达式校验器：先校验字段结构，再交给 Quartz 解析。
 *
 * @author ruanzh
 * @since 1.0
 */
public class CronExpressionValidator implements ConstraintValidator<ValidCron, String> {

    /** 递增步长最大位数，与前端输入上限保持一致。 */
    private static final int MAX_STEP_LENGTH = 5;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String[] fields = value.trim().split("\\s+");
        if (fields.length != 6 && fields.length != 7) {
            return false;
        }
        if (fields.length == 7 && !isValidYear(fields[6])) {
            return false;
        }
        String[] names = {null, null, null, null, null, "SUN,MON,TUE,WED,THU,FRI,SAT"};
        int[] minimums = {0, 0, 0, 1, 1, 1};
        int[] maximums = {59, 59, 23, 31, 12, 7};
        boolean[] allowQuestion = {false, false, false, true, false, true};
        boolean[] allowDayOfMonthLast = {false, false, false, true, false, false};
        for (int index = 0; index < 6; index++) {
            if (!isValidField(fields[index], minimums[index], maximums[index], names[index],
                    allowQuestion[index], allowDayOfMonthLast[index])) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidYear(String field) {
        for (String part : field.split(",", -1)) {
            String range = stripStep(part);
            if (range == null || range.equals("?")) {
                return false;
            }
            int dash = range.indexOf('-');
            if (dash >= 0) {
                if (!isIntegerInRange(range.substring(0, dash), 1970, 2199)
                        || !isIntegerInRange(range.substring(dash + 1), 1970, 2199)) {
                    return false;
                }
            } else if (!isIntegerInRange(range, 1970, 2199)) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidField(String field, int minimum, int maximum, String names,
                                 boolean allowQuestion, boolean allowLastDay) {
        for (String part : field.split(",", -1)) {
            if (!isValidPart(part, minimum, maximum, names, allowQuestion, allowLastDay)) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidPart(String part, int minimum, int maximum, String names,
                                boolean allowQuestion, boolean allowLastDay) {
        String range = stripStep(part);
        if (range == null || range.isEmpty()) {
            return false;
        }
        if ("*".equals(range)) {
            return true;
        }
        if ("?".equals(range)) {
            return allowQuestion;
        }
        int dash = range.indexOf('-');
        if (dash > 0) {
            return isValidValue(range.substring(0, dash), minimum, maximum, names)
                    && isValidValue(range.substring(dash + 1), minimum, maximum, names);
        }
        if (dash == 0 || range.indexOf('-', dash + 1) >= 0) {
            return false;
        }
        if ("L".equals(range)) {
            return allowLastDay;
        }
        if (names != null) {
            if (range.endsWith("L") && range.length() > 1) {
                return isValidValue(range.substring(0, range.length() - 1), minimum, maximum, names);
            }
            if (range.matches(".*#[1-5]$")) {
                return isValidValue(range.substring(0, range.lastIndexOf('#')), minimum, maximum, names);
            }
            if (range.matches(".*L[1-7]$")) {
                return isValidValue(range.substring(0, range.lastIndexOf('L')), minimum, maximum, names);
            }
        }
        if (range.endsWith("W")) {
            return isValidValue(range.substring(0, range.length() - 1), minimum, maximum, names);
        }
        return isValidValue(range, minimum, maximum, names);
    }

    /** 去掉可选的递增步长；步长必须为正整数。 */
    private String stripStep(String part) {
        int slash = part.indexOf('/');
        if (slash < 0) {
            return part;
        }
        String step = part.substring(slash + 1);
        if (step.length() > MAX_STEP_LENGTH || !isDigits(step)) {
            return null;
        }
        try {
            if (Integer.parseInt(step) <= 0) {
                return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return part.substring(0, slash);
    }

    private boolean isValidValue(String value, int minimum, int maximum, String names) {
        if (value.isEmpty()) {
            return false;
        }
        if (isDigits(value)) {
            return isIntegerInRange(value, minimum, maximum);
        }
        return names != null && names.contains(value.toUpperCase());
    }

    private boolean isIntegerInRange(String value, int minimum, int maximum) {
        if (!isDigits(value)) {
            return false;
        }
        int number = Integer.parseInt(value);
        return number >= minimum && number <= maximum;
    }

    private boolean isDigits(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int index = 0; index < text.length(); index++) {
            if (!Character.isDigit(text.charAt(index))) {
                return false;
            }
        }
        return true;
    }
}
