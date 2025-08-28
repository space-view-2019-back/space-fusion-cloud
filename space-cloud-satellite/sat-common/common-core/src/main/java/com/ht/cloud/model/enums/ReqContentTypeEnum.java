package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ReqContentTypeEnum {
    APPEND_URL("append_url", "追加URL"),
    PARAM_JSON("param_json", "Json参数"),
    OBJ_APPEND_URL("obj_append_url", "对象追加URL"),
    OBJ_APPEND_PARAM_URL("obj_append_param_url", "对象追加参数URL"),
    APPEND_URL_JSON("append_url_json", "追加URL,部分内容Json参数发送");

    private String code;
    private String desc;

    public static ReqContentTypeEnum getEnum(String code) {
        ReqContentTypeEnum[] enums = ReqContentTypeEnum.values();
        for (ReqContentTypeEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

}
