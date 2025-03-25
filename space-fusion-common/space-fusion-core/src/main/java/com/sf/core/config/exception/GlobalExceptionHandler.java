package com.sf.core.config.exception;


import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ResponseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)  // 确保 common 的异常处理优先执行
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ResponseBody
    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public CommonResponse<String> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        return CommonResponse.validateFailed(fieldError.getField() + ":" + fieldError.getDefaultMessage());
    }

    @ResponseBody
    @ExceptionHandler(value = MissingServletRequestParameterException.class)
    public CommonResponse<String> handleMissingServletRequestParameterException(MissingServletRequestParameterException e) {
        return CommonResponse.validateFailed(e.getMessage());
    }

    @ResponseBody
    @ExceptionHandler(value = Exception.class)
    public CommonResponse<Object> errorHandler(Exception e) {
        printError(e);
        return CommonResponse.error(ResponseEnum.FAILED, "请求失败，请稍后尝试");
    }

    @ResponseBody
    @ExceptionHandler(value = InvalidParamException.class)
    public CommonResponse<String> handleInvalidParamException(InvalidParamException e) {
        log.error(e.getMessage());
        return CommonResponse.error(ResponseEnum.FAILED, e.getMessage());
    }

    private void printError(Exception e) {
        log.error(e.getMessage(), e);
    }

}
