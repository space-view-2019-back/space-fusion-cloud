package com.sf.core.model.bo;


import cn.hutool.core.util.StrUtil;
import com.sf.core.model.enums.ResponseEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * @program: sat_manager
 * @description: 后端请求返回的对象
 * @author: JiachengLai
 * @create: 2020-08-03
 **/
@Slf4j
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommonResponse<T> {
    /**
     * 返回状态 true：成功 false：失败
     */
    private boolean status;

    /**
     * 错误编码(404等...)，详见ErrorResponseEnum
     */
    private ResponseEnum code;

    /**
     * 错误消息(缺少必填参数等...)
     */
    private String msg;

    /**
     * 返回数据
     */
    private T info;

    /**
     * 成功返回结果，不带任何数据
     */
    public static <T> CommonResponse<T> success() {
        return CommonResponse.success(null);
    }

    /**
     * 成功返回结果，带数据
     *
     * @param data 接口返回的数据
     */
    public static <T> CommonResponse<T> success(T data) {
        return new CommonResponse<>(true, ResponseEnum.OK, null, data);
    }

    /**
     * 失败返回结果
     *
     * @param errorMessage 错误消息
     */
    public static <T> CommonResponse<T> error(String errorMessage) {
        log.error(errorMessage);
        return new CommonResponse<>(
                false,
                ResponseEnum.FAILED,
                errorMessage,
                null
        );
    }

    public static <T> CommonResponse<T> errorID() {
        return new CommonResponse<>(
                false,
                ResponseEnum.FAILED,
                "ID错误",
                null
        );
    }

    public static <T> CommonResponse<T> error404() {
        return new CommonResponse<>(
                false,
                ResponseEnum.NOT_FOUND,
                StrUtil.EMPTY,
                null
        );
    }

    public static <T> CommonResponse<T> error403() {
        return new CommonResponse<>(
                false,
                ResponseEnum.FORBIDDEN,
                "权限不足",
                null
        );
    }

    public static <T> CommonResponse<T> error503() {
        return new CommonResponse<>(
                false,
                ResponseEnum.SERVICE_UNAVAILABLE,
                "服务异常",
                null
        );
    }

    public static <T> CommonResponse<T> errorEdit() {
        return new CommonResponse<>(
                false,
                ResponseEnum.FAILED,
                "改状态不可编辑",
                null
        );
    }

    public static <T> CommonResponse<T> errorMsg(String errorMessage) {
        log.error(errorMessage);
        return new CommonResponse<>(
                false,
                ResponseEnum.FAILED,
                errorMessage,
                null
        );
    }

    public static <T> CommonResponse<T> validateFailed(String errorMessage) {
        log.error(errorMessage);
        return new CommonResponse<>(
                false,
                ResponseEnum.VALIDATE_FAILED,
                errorMessage,
                null
        );
    }

    public static <T> CommonResponse<T> forbidden() {
        return new CommonResponse<>(
                false,
                ResponseEnum.FORBIDDEN,
                ResponseEnum.FORBIDDEN.getMsg(),
                null
        );
    }

    public static <T> CommonResponse<T> error(ResponseEnum responseEnum, String errorMessage) {
        return new CommonResponse<>(
                false,
                responseEnum,
                errorMessage,
                null
        );
    }

    /**
     * 失败返回结果
     *
     * @param responseEnum 错误类型枚举类
     */
    public static <T> CommonResponse<T> error(ResponseEnum responseEnum) {
        return new CommonResponse<>(
                false,
                responseEnum,
                responseEnum.getMsg(),
                null
        );
    }

    /**
     * 参数验证失败返回结果
     *
     * @param message 参数校验失败返回消息
     */
    public static <T> CommonResponse<T> validateError(String message) {
        return new CommonResponse<>(
                false,
                ResponseEnum.VALIDATE_FAILED,
                message,
                null
        );
    }

    public static <T> CommonResponse<T> validateErrorMsg(String message) {
        return new CommonResponse<>(
                false,
                ResponseEnum.VALIDATE_FAILED,
                ResponseEnum.VALIDATE_FAILED.getMsg() + "：" + message,
                null
        );
    }

    public static <T> CommonResponse<T> validateError() {
        return new CommonResponse<>(
                false,
                ResponseEnum.VALIDATE_FAILED,
                ResponseEnum.VALIDATE_FAILED.getMsg(),
                null
        );
    }

    public static CommonResponse<String> operationConfirm(String msg, String info) {
        return new CommonResponse<>(
                false,
                ResponseEnum.OPERATION_CONFIRM,
                msg,
                info
        );
    }


}
