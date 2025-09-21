package com.wfms.exception;

public class InvalidProcessException extends RuntimeException {
    public InvalidProcessException(String message) {
        super(message);
    }

    public InvalidProcessException() {
        super("当前流程已更新，请刷新");
    }
}
