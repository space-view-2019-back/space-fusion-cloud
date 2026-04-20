package com.sf.core.utils;

import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.List;

@Slf4j
public class ExcelUtils {

    public static <T> List<T> readerSheetData(ExcelReader reader, String sheetName, Class<T> cls) {
        reader.setSheet(sheetName);
        return reader.readAll(cls);
    }


    /**
     *  读取xls 文件
     * @param bookStream
     * @param sheetName
     * @param cls  这里面的字段使用新版特性，@ Alias
     * @return
     * @param <T>
     */
    public static <T> List<T> readerSheetData(InputStream bookStream, String sheetName, Class<T> cls) {
        return readerSheetData(ExcelUtil.getReader(bookStream), sheetName,cls);
    }

    public static <T> List<T> readerSheetData(InputStream bookStream,  Class<T> cls) {
       return ExcelUtil.getReader(bookStream).readAll(cls);
    }


}
