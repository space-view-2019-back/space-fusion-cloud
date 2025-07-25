package com.ht.cloud.model.socket;

import com.ht.cloud.enums.SocketFormatEnums;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SocketDataFormat {

    /**
     * socket 类型
     */
    @NotNull
    private SocketFormatEnums type;

    /**
     * 数据内容
     */
    @NotBlank
    private String data;

    public SocketDataFormat(SocketFormatEnums type) {
        this.type = type;
    }

    public static   String makeJsonData(Object data) {
        return JacksonUtil.toJsonString(new SocketDataFormat(SocketFormatEnums.DATA,String.valueOf(data)));
    }

    public static   String makeEndData() {
        return JacksonUtil.toJsonString(new SocketDataFormat(SocketFormatEnums.END));
    }

    public static   String makeErrorData(Object data) {
        return JacksonUtil.toJsonString(new SocketDataFormat(SocketFormatEnums.ERROR,String.valueOf(data)));
    }

    public static   String makeCloseData(Object data) {
        return JacksonUtil.toJsonString(new SocketDataFormat(SocketFormatEnums.CLOSE,String.valueOf(data)));
    }
}
