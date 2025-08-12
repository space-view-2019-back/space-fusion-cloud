package com.wfms.util;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.core.exception.InvalidParamException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ValidateUtil {
    private static Validator validatorFactory = Validation.buildDefaultValidatorFactory().getValidator();

    /**
     * 校验器
     *
     * @param list 参数
     * @param <T>  参数类型
     * @return
     */
    public static <T> String valid(List<T> list) {
        if (CollectionUtil.isEmpty(list)) {
            throw new InvalidParamException("数据集合为空");
        }
        for (T t : list) {
            Set<ConstraintViolation<T>> errors = validatorFactory.validate(t);
            List<String> errorList = errors.stream().map(error -> error.getPropertyPath().toString() + ":" + error.getMessage() + ",当前值：" + error.getInvalidValue()).collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(errorList)) {
                throw new InvalidParamException(errorList.get(0));
            }
        }
        return StrUtil.EMPTY;
    }

    public static <T> String valid(T t) {
        Set<ConstraintViolation<T>> errors = validatorFactory.validate(t);
        List<String> errorList = errors.stream().map(error -> error.getMessage()).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(errorList)) {
            throw new InvalidParamException(errorList.get(0));
        }
        return StrUtil.EMPTY;
    }

}
