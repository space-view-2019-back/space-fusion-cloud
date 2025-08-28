package com.ht.cloud.annotation;

import com.ht.cloud.model.enums.XmlFiledTypeEnum;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD, ElementType.ANNOTATION_TYPE})
public @interface XmlFiled {

    /**
     * 自定义名称
     */
    String value() default "";

    /**
     * 追加字符串
     */
    String append() default "";

    /**
     * 类型
     *
     * @return
     */
    XmlFiledTypeEnum type() default XmlFiledTypeEnum.ATTRIBUTE;

    boolean onlyShowNodes() default false;

}
