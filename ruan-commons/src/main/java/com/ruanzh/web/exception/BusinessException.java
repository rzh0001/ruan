package com.ruanzh.web.exception;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.ErrorCode;
import lombok.Getter;

/**
 * 业务异常基类
 * <p>
 * 所有业务异常应通过此类抛出，使用明确的 {@link ErrorCode} 传递错误语义。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
public class BusinessException extends RuntimeException {
    private final Integer code;

    /**
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * @param errorCode 错误码枚举
     * @param message   自定义错误消息（覆盖枚举默认消息）
     */
    public BusinessException(ErrorCode errorCode,
                             String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    /**
     * @param code    自定义错误码
     * @param message 错误消息
     */
    public BusinessException(Integer code,
                             String message) {
        super(message);
        this.code = code;
    }

    /**
     * 支持占位符的构造方法，默认错误码为 BAD_REQUEST(400)
     *
     * @param format 消息模板（Slf4j 风格占位符）
     * @param args   模板参数
     */
    public BusinessException(String format,
                             Object... args) {
        super(StrUtil.format(format, args));
        this.code = ErrorCode.BAD_REQUEST.getCode();
    }

}
