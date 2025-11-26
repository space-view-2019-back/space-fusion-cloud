package com.sf.suite.handle;

import com.sf.suite.config.ReplaceConfig;
import com.sf.suite.config.ReplaceData;
import com.sf.suite.config.ReplaceResult;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.file.Path;

/**
 * Excel 文件关键词替换工具
 * 支持格式：XLS, XLSX
 */
public class OfficeExcel {
    
    public static void replace(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws Exception {
        String ext = src.toString().toLowerCase();
        if (ext.endsWith(".xlsx")) {
            replaceXlsx(src, dst, replaceData, config);
        } else {
            replaceXls(src, dst, replaceData, config);
        }
    }

    // XLS 老格式处理
    private static void replaceXls(Path src, Path dst, ReplaceData replaceData, ReplaceConfig config) throws Exception {
        try (InputStream is = new FileInputStream(src.toFile());
             HSSFWorkbook workbook = new HSSFWorkbook(is)) {
            // 再执行替换
            replaceInWorkbook(workbook, replaceData, config);
            if(replaceData.hasData()){
                try (OutputStream os = new FileOutputStream(dst.toFile())) {
                    workbook.write(os);
                }
            }
        }
    }

    // XLSX 新格式处理
    private static void replaceXlsx(Path src, Path dst, ReplaceData replaceData, ReplaceConfig config) throws Exception {
        try (InputStream is = new FileInputStream(src.toFile());
             XSSFWorkbook workbook = new XSSFWorkbook(is)) {
            // 再执行替换
            replaceInWorkbook(workbook, replaceData, config);
            if(replaceData.hasData()){
                try (OutputStream os = new FileOutputStream(dst.toFile())) {
                    workbook.write(os);
                }
            }
        }
    }


    // 通用工作簿处理方法
    private static void replaceInWorkbook(Workbook workbook, ReplaceData replaceData, ReplaceConfig config) {
        int sheetCount = workbook.getNumberOfSheets();
        for (int i = 0; i < sheetCount; i++) {
            Sheet sheet = workbook.getSheetAt(i);
            for (Row row : sheet) {
                if (row == null) continue;
                for (Cell cell : row) {
                    if (cell == null) continue;
                    // 只处理字符串类型的单元格
                    if (cell.getCellType() == CellType.STRING) {
                        String oldValue = cell.getStringCellValue();
                        ReplaceResult replaceResult = config.replace(oldValue, replaceData);
                        if (replaceResult.isSuccess()) {
                            cell.setCellValue(replaceResult.getData());
                        }
                    }
                }
            }
        }
    }
}
