package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelWriter;
import com.baomidou.mybatisplus.annotation.TableField;
import com.taobao.api.internal.mapping.ApiField;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
public class ExcelUtils {


    public static void setHeaderAlias(ExcelReader reader, Class cls) {
        List<Field> fields = new ArrayList<>();
        fields.addAll(Arrays.stream(cls.getDeclaredFields()).collect(Collectors.toList()));
        if (ObjectUtil.isNotNull(cls.getSuperclass())) {
            fields.addAll(Arrays.stream(cls.getSuperclass().getDeclaredFields()).collect(Collectors.toList()));
        }
        for (Field filed : fields) {
            TableField apiModelProperty = filed.getAnnotation(TableField.class);
            reader.addHeaderAlias(apiModelProperty.value(), filed.getName());
        }
    }

    public static <T> List<T> readerSheetData(ExcelReader reader, String sheetName, Class<T> cls) {
        List<Field> fields = new ArrayList<>();
        fields.addAll(Arrays.stream(cls.getDeclaredFields()).collect(Collectors.toList()));
        if (ObjectUtil.isNotNull(cls.getSuperclass())) {
            fields.addAll(Arrays.stream(cls.getSuperclass().getDeclaredFields()).collect(Collectors.toList()));
        }
        for (Field filed : fields) {
            TableField tableField = filed.getAnnotation(TableField.class);
            if (ObjectUtil.isNotNull(tableField)) {
                for (String valFiled : tableField.value().split(cn.hutool.core.util.StrUtil.AT)) {
                    reader.addHeaderAlias(valFiled, filed.getName());
                }
            }
        }
        reader.setSheet(sheetName);
        return reader.readAll(cls);
    }



}
