package com.sf.core.handlers;

import com.baomidou.mybatisplus.extension.handlers.AbstractJsonTypeHandler;
import com.sf.core.utils.JacksonUtil;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.lang.reflect.Field;

/**
 * @program: sat-manager-cloud
 * @description: 自定义MybatisPlus字段Handler
 * @author: JiachengLai
 * @create: 2024-02-18
 **/
@MappedTypes({Object.class})
@MappedJdbcTypes({JdbcType.VARCHAR})
public class JacksonTypeHandler extends AbstractJsonTypeHandler<Object> {

    public JacksonTypeHandler(Class<?> type) {
        super(type);
    }

    public JacksonTypeHandler(Class<?> type, Field field) {
        super(type, field);
    }

    @Override
    public Object parse(String json) {
        return JacksonUtil.parseObjectStrictly(json, this.type);
    }

    @Override
    public String toJson(Object obj) {
        return JacksonUtil.toJsonStringStrictly(obj);
    }

}
