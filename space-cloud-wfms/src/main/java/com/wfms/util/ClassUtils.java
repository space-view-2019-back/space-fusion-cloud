package com.wfms.util;

import cn.hutool.core.util.ClassUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;

@Slf4j
@Getter
@Component
public class ClassUtils extends ClassUtil {

    public static Object getFieldValue(Object obj, String filedName) {
        Class cls = obj.getClass();
        Field filed = null;
        try {
            filed = cls.getField(filedName);
        } catch (Exception e) {
            try {
                filed = cls.getDeclaredField(filedName);
            } catch (Exception e2) {
            }
        }
        filed.setAccessible(true);
        try {
            return filed.get(obj);
        } catch (Exception e) {
        }
        return null;
    }


    public static void setFieldValue(Object obj, String filedName, Object value) {
        Class cls = obj.getClass();
        Field filed = null;
        try {
            filed = cls.getField(filedName);
        } catch (Exception e) {
            try {
                filed = cls.getDeclaredField(filedName);
            } catch (Exception e2) {
            }
        }
        filed.setAccessible(true);
        try {
            filed.set(obj, value);
        } catch (Exception e) {
        }
    }


}


