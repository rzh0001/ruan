package com.ruanzh.auth.apikey;

/**
 * 请求体超过上限（413）时抛出。
 *
 * @author ruanzh
 * @since 1.0
 */
public class ApiKeyPayloadTooLargeException extends RuntimeException {

    public ApiKeyPayloadTooLargeException(String message) {
        super(message);
    }
}
