package com.ht.cloud.config.valid;


import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
@Target({ElementType.TYPE}) // 应用于类级别
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PlanValidator.class) // 指定校验器
public @interface ValidPlan {
    String message() default "计划信息校验失败";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}