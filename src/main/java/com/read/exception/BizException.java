package com.read.exception;

/**
 * 业务异常：用于表达“用户操作不符合业务规则”的情况。
 * 由 Service 层抛出，Action 层捕获后转成页面提示，不打印堆栈。
 */
public class BizException extends RuntimeException {

    public BizException(String message) {
        super(message);
    }
}
