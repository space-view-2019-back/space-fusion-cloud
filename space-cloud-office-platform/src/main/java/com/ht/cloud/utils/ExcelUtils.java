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
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URLEncoder;
import java.nio.file.Path;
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

    /**
     * 将doc文件转换为docx文件，返回转换后的docx文件对象
     * @param docFile doc文件
     * @param tempDir 临时目录
     * @return 转换后的docx文件
     * @throws IOException IO异常
     */
    public static File convertDocToDocx(File docFile, Path tempDir) throws IOException {
        // 目标docx文件名
        String docxFileName = docFile.getName().replaceAll("\\.doc$", ".docx");
        Path docxFilePath = tempDir.resolve(docxFileName);
        File docxFile = docxFilePath.toFile();
        // 使用POI进行转换
        try (java.io.FileInputStream fis = new java.io.FileInputStream(docFile);
             HWPFDocument doc = new HWPFDocument(fis);
             java.io.FileOutputStream fos = new java.io.FileOutputStream(docxFile)) {
            XWPFDocument docx = new XWPFDocument();
            // 这里只能简单转换文本内容，复杂格式需用第三方库
            String text = doc.getDocumentText();
            XWPFParagraph p = docx.createParagraph();
            XWPFRun run = p.createRun();
            run.setText(text);
            docx.write(fos);
        }
        return docxFile;
    }

}
