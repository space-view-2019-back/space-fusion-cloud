package com.wfms.config;

import com.wfms.bo.CommonResponse;
import com.wfms.enums.ErrorResponseEnum;
import com.sf.core.exception.InvalidParamException;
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
public class GlobalExceptionHandler extends com.sf.core.config.exception.GlobalExceptionHandler {

    @ResponseBody
    @ExceptionHandler(value = InvalidProcessException.class)
    public CommonResponse<String> handleInvalidProcessException(InvalidProcessException e) {
        return CommonResponse.error(ErrorResponseEnum.EXPIRE_PROCESS, e.getMessage());
    }

}

