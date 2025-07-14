package com.wfms.config;

import com.wfms.bo.CommonResponse;
import com.wfms.enums.ErrorResponseEnum;
import com.wfms.exception.InvalidParamException;
import com.wfms.exception.InvalidProcessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ResponseBody
    @ExceptionHandler(value = Exception.class)
    public CommonResponse<String> handleException(Exception e) {
        log.error("异常", e);
        return CommonResponse.error(ErrorResponseEnum.FAILED, e.getMessage());
    }

    @ResponseBody
    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public CommonResponse<String> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        return CommonResponse.error(ErrorResponseEnum.BAD_REQUEST, fieldError.getField() + ":" + fieldError.getDefaultMessage() + ",当前值：" + fieldError.getRejectedValue());
    }

    @ResponseBody
    @ExceptionHandler(value = HttpMessageNotReadableException.class)
    public CommonResponse<String> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        return CommonResponse.error(ErrorResponseEnum.BAD_REQUEST, e.getMessage());
    }

    @ResponseBody
    @ExceptionHandler(value = InvalidParamException.class)
    public CommonResponse<String> handleInvalidParamException(InvalidParamException e) {
        return CommonResponse.error(ErrorResponseEnum.FAILED, e.getMessage());
    }

    @ResponseBody
    @ExceptionHandler(value = InvalidProcessException.class)
    public CommonResponse<String> handleInvalidProcessException(InvalidProcessException e) {
        return CommonResponse.error(ErrorResponseEnum.EXPIRE_PROCESS, e.getMessage());
    }

}

