package com.sf.core.annotation;


import com.sf.core.model.enums.ApiTypeEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface SatPermission {

    /**
     * 关联卫星
     */
    boolean satellite() default false;

    /**
     * 权限描述
     */
    String apiDesc();

    /**
     * API 类型
     *
     * @return
     */
    ApiTypeEnum type() default ApiTypeEnum.OPEN_API;

}
