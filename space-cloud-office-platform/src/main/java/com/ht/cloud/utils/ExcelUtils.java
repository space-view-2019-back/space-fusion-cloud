package com.ht.cloud.utils;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.dto.MergeExcelDTO;
import com.ht.cloud.model.dto.meeting.MeetingRoomUseInfoExcelReadDTO;
import com.taobao.api.internal.mapping.ApiField;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URLEncoder;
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

    /**
     * 从第二行开始解析，且第一行必须有数据
     * @param reader
     * @param sheetName
     * @param cls
     * @return
     * @param <T>
     */
    public static <T> List<T> readerSheetDataTwoLine(ExcelReader reader, String sheetName, Class<T> cls) {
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
        // 校验第一行必须有数据，否则抛出异常
        List<List<Object>> allRows = reader.read(0, 1, false);
        if (allRows == null || allRows.isEmpty() || allRows.get(0) == null || allRows.get(0).isEmpty()) {
            throw new RuntimeException("Excel第一行（表头）必须有数据");
        }
        // 跳过第一行，只解析第2行及之后的数据
        int totalRows = reader.getRowCount();
        if (totalRows <= 1) {
            return new ArrayList<>();
        }
        return reader.read(1, totalRows, cls);
    }


    public static void writerSheetData(File outFile, List<?> dataList, MergeExcelDTO mergeExcelDTO) {
        ExcelWriter writer = ExcelUtil.getWriter(true);
        Class<?> cla = dataList.getFirst().getClass();
        setRowAlias(writer, cla);
        if(ObjectUtil.isNotNull(mergeExcelDTO)){
            writer.merge(mergeExcelDTO.getFirstRow(),mergeExcelDTO.getLastRow(),mergeExcelDTO.getFirstColumn(),mergeExcelDTO.getLastColumn(),mergeExcelDTO.getContent(),Boolean.FALSE);
        }
        writer.write(dataList,true);
        try {
            writer.flush(new FileOutputStream(outFile));
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } finally {
            writer.close();
        }
    }

    private static void setRowAlias(ExcelWriter writer, Class<?> cls) {
        List<Field> fields = Arrays.stream(cls.getDeclaredFields()).collect(Collectors.toList());
        AtomicInteger count = new AtomicInteger(0);
        for (Field filed : fields) {
            TableField tableField = filed.getAnnotation(TableField.class);
            if (ObjectUtil.isNotNull(tableField)) {
                writer.addHeaderAlias(filed.getName(), tableField.value());
                writer.getSheet().setColumnWidth(count.getAndIncrement(), 255*3 * filed.getName().length());
            }

        }
    }

    public static  void outFile(HttpServletResponse response, File tempFile) {
        try {
        String fileName = URLEncoder.encode(tempFile.getName(), "UTF-8");
        /* 输出Excel字节流到页面， response为HttpServletResponse对象 */
        response.setContentType("application/vnd.ms-excel;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);
        response.setHeader("File-Name", fileName);
//            response.setHeader("Content-Disposition", "attachment;filename=" +  fileName);
//            response.setHeader("File-Name",  fileName);
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition,File-Name");
        ServletOutputStream outputStream = response.getOutputStream();
        outputStream.write(FileUtil.readBytes(tempFile));
        outputStream.close();
        tempFile.delete();
        } catch (Exception e) {
            log.error("输出文件失败！！！"+tempFile.getName());
        }
    }

}
