package com.ruanzh.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Quartz cron 表达式校验器测试。 */
class CronExpressionValidatorTest {

    private final CronExpressionValidator validator = new CronExpressionValidator();

    @Test
    void acceptsSixAndSevenFieldQuartzExpressions() {
        assertTrue(validator.isValid("0 0/5 * * * ?", null));
        assertTrue(validator.isValid("0 0 12 ? * MON-FRI", null));
        assertTrue(validator.isValid("0 15 10 ? * 6L 2026", null));
        assertTrue(validator.isValid("0 0 0 L * ?", null));
    }

    @Test
    void rejectsOutOfRangeFieldsAndMalformedExpressions() {
        assertFalse(validator.isValid("0 60 * * * ?", null));
        assertFalse(validator.isValid("0 0 24 * * ?", null));
        assertFalse(validator.isValid("0 0 0 32 * ?", null));
        assertFalse(validator.isValid("0 0/0 * * * ?", null));
        assertFalse(validator.isValid("*/5 * * * *", null));
        assertFalse(validator.isValid("", null));
        assertFalse(validator.isValid(null, null));
    }

    @Test
    void rejectsOverlongStepWithoutNumberFormatException() {
        assertFalse(validator.isValid("0 0/" + "9".repeat(21) + " * * * ?", null));
    }
}
