package com.wfms.bo;

import com.wfms.enums.WebSocketPushEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketMessage implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 内容
     */
    private Object content;

    /**
     * 详见 WebSocketPushEnum
     */
    private WebSocketPushEnum type;

}
