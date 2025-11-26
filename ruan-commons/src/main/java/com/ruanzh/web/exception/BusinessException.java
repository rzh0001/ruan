package com.ruanzh.web.exception;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.ErrorCode;
import lombok.Getter;

/**
 * BusinessException 业务异常基类
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
public class BusinessException extends RuntimeException {
    private final Integer code;

    public BusinessException(String message) {
        super(message);
        this.code = ErrorCode.INTERNAL_SERVER_ERROR.getCode();
    }

    public BusinessException(Integer code,
                             String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BusinessException(ErrorCode errorCode,
                             String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    /**
     * 支持占位符的构造方法
     */
    public BusinessException(String format,
                             Object... args) {
        super(StrUtil.format(format, args));
        this.code = ErrorCode.BAD_REQUEST.getCode();
    }

}
