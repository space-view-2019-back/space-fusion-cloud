package com.ht.cloud.forest.ragflow.model;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public abstract class CommonResponse {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 响应状态码
     */
    private Integer code;

    /**
     * 错误信息，成功时为null
     */
    private String message;

    /**
     * 响应数据
     */
    private Object data;


    /**
     * 获取指定类型的响应数据
     *
     * @param clazz 目标类型
     * @param <T> 类型参数
     * @return 转换后的数据对象
     */
    public <T> T getData(Class<T> clazz) {
        if (data == null) {
            return null;
        }
        return OBJECT_MAPPER.convertValue(data, clazz);
    }

    /**
     * 获取指定类型的响应数据List
     *
     * @param clazz 目标类型
     * @param <T> 类型参数
     * @return 转换后的数据对象
     */
    public <T> List<T> getDataList(Class<T> clazz) {
        if (data == null) {
            return Collections.emptyList();
        }
        JavaType type = OBJECT_MAPPER.getTypeFactory()
                .constructCollectionType(List.class, clazz);
        return OBJECT_MAPPER.convertValue(data, type);
    }

}
