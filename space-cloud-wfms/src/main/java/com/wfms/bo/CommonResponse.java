package com.wfms.bo;


import com.wfms.enums.ErrorResponseEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CommonResponse<T> {
    /**
     * 返回状态 true：成功 false：失败
     */
    private boolean success;

    /**
     * 错误编码(404等...)，详见ErrorResponseEnum
     */
    private String code;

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
     * gzip阈值，
     */
    private static final Long GZIP_THRESHOLD = 1024 * 1024 * 1L;


    public CommonResponse(boolean success, String code, String msg, T info) {
        this.success = success;
        this.code = code;
        this.msg = msg;
        this.info = info;
    }

    /**
     * 成功返回结果，带数据
     *
     * @param data 接口返回的数据
     */
    public static <T> CommonResponse<T> success(T data) {
        return new CommonResponse<>(true, null, null, data);
    }

    /**
     * 失败返回结果
     *
     * @param errorMessage 错误消息
     */
    public static <T> CommonResponse<T> error(String errorMessage) {
        return new CommonResponse<>(
                false,
                ErrorResponseEnum.FAILED.getErrorCode(),
                errorMessage,
                null
        );
    }

    public static <T> CommonResponse<T> errorId() {
        return new CommonResponse<>(
                false,
                ErrorResponseEnum.FAILED.getErrorCode(),
                "ID错误",
                null
        );
    }

    public static <T> CommonResponse<T> errorEdit() {
        return new CommonResponse<>(
                false,
                ErrorResponseEnum.FAILED.getErrorCode(),
                "改状态不可编辑",
                null
        );
    }

    /**
     * 失败返回结果
     *
     * @param errorResponseEnum 错误类型枚举类
     */
    public static <T> CommonResponse<T> error(ErrorResponseEnum errorResponseEnum) {
        return new CommonResponse<>(
                false,
                errorResponseEnum.getErrorCode(),
                errorResponseEnum.getErrorMsg(),
                null
        );
    }

    public static <T> CommonResponse<T> error(ErrorResponseEnum errorResponseEnum, String errorMessage) {
        return new CommonResponse<>(
                false,
                errorResponseEnum.getErrorCode(),
                errorMessage,
                null
        );
    }

}