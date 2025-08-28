package com.wfms.config;

import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ResponseEnum;
import com.wfms.exception.InvalidProcessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

@ControllerAdvice
@Slf4j
public class WfmsGlobalExceptionHandler extends com.sf.core.config.exception.GlobalExceptionHandler {

    @ResponseBody
    @ExceptionHandler(value = InvalidProcessException.class)
    public CommonResponse<String> handleInvalidProcessException(InvalidProcessException e) {
        return CommonResponse.error(ResponseEnum.EXPIRE_PROCESS, e.getMessage());
    }

}

