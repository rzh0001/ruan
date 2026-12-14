package com.ruanzh.sys.entity.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link UpdateProfileReq} 的字段约束校验：字段可选，但传入即须满足格式/长度约束。
 */
class UpdateProfileReqTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (factory != null) {
            factory.close();
        }
    }

    private static Set<String> fields(UpdateProfileReq req) {
        return validator.validate(req).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void allFieldsNull_isValid() {
        assertTrue(fields(new UpdateProfileReq()).isEmpty());
    }

    @Test
    void validValues_isValid() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setNickname("张三");
        req.setMobile("13800138000");
        req.setEmail("zhangsan@example.com");
        req.setAvatar("https://example.com/avatar.png");
        req.setRealName("张三丰");
        assertTrue(fields(req).isEmpty());
    }

    @Test
    void blankNickname_isRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setNickname("   ");
        assertTrue(fields(req).contains("nickname"));
    }

    @Test
    void tooLongNickname_isRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setNickname("a".repeat(51));
        assertTrue(fields(req).contains("nickname"));
    }

    @Test
    void invalidEmail_isRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setEmail("not-an-email");
        assertTrue(fields(req).contains("email"));
    }

    @Test
    void blankEmail_isRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setEmail("   ");
        assertTrue(fields(req).contains("email"));
    }

    @Test
    void invalidMobile_isRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setMobile("12345");
        assertTrue(fields(req).contains("mobile"));
    }

    @Test
    void tooLongAvatarAndRealName_areRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setAvatar("a".repeat(501));
        req.setRealName("b".repeat(101));
        Set<String> fields = fields(req);
        assertTrue(fields.contains("avatar"));
        assertTrue(fields.contains("realName"));
        assertEquals(2, fields.size());
    }
}
