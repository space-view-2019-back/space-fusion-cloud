package com.sf.suite.handle;

import cn.hutool.core.util.StrUtil;
import com.sf.suite.config.ReplaceConfig;
import com.sf.suite.config.ReplaceData;
import com.sf.suite.config.ReplaceResult;
import org.apache.poi.hslf.usermodel.*;
import org.apache.poi.xslf.usermodel.*;

import java.io.*;
import java.nio.file.Path;
import java.util.List;

/**
 * PowerPoint 文件关键词替换工具
 * 支持格式：PPT, PPTX, PPS
 */
public class OfficePpt {

    public static void replace(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws Exception {
        String ext = src.toString().toLowerCase();
        if (ext.endsWith(".pptx") || ext.endsWith(".ppsx")) {
            replacePptx(replaceData,src, dst, config);
        } else {
            replacePpt(replaceData,src, dst, config);
        }
    }

    // PPT 老格式处理
    private static void replacePpt(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws Exception {
        try (InputStream is = new FileInputStream(src.toFile());
             HSLFSlideShow ppt = new HSLFSlideShow(is)) {
            // 再执行替换
            List<HSLFSlide> slides = ppt.getSlides();
            for (HSLFSlide slide : slides) {
                List<HSLFShape> shapes = slide.getShapes();
                for (HSLFShape shape : shapes) {
                    if (shape instanceof HSLFTextShape) {
                        HSLFTextShape textShape = (HSLFTextShape) shape;
                        String text = textShape.getText();
                        if (StrUtil.isNotBlank(text)) {
                            ReplaceResult replaceResult = config.replace(text, replaceData);
                            if (replaceResult.isSuccess()) {
                                textShape.setText(replaceResult.getData());
                            }
                        }
                    } else if (shape instanceof HSLFTable) {
                        replaceInHslfTable((HSLFTable) shape, replaceData, config);
                    }
                }
            }
            if(replaceData.hasData()){
                try (OutputStream os = new FileOutputStream(dst.toFile())) {
                    ppt.write(os);
                }
            }

        }
    }

    // PPTX 新格式处理
    private static void replacePptx(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws Exception {
        try (InputStream is = new FileInputStream(src.toFile());
             XMLSlideShow pptx = new XMLSlideShow(is)) {
            // 再执行替换
            List<XSLFSlide> slides = pptx.getSlides();
            for (XSLFSlide slide : slides) {
                List<XSLFShape> shapes = slide.getShapes();
                for (XSLFShape shape : shapes) {
                    if (shape instanceof XSLFTextShape) {
                        replaceInXslfTextShape((XSLFTextShape) shape, replaceData, config);
                    } else if (shape instanceof XSLFTable) {
                        replaceInXslfTable((XSLFTable) shape, replaceData, config);
                    } else if (shape instanceof XSLFGroupShape) {
                        replaceInXslfGroup((XSLFGroupShape) shape, replaceData, config);
                    }
                }
            }
            if(replaceData.hasData()){
                try (OutputStream os = new FileOutputStream(dst.toFile())) {
                    pptx.write(os);
                }
            }
        }
    }



    // 处理 PPTX 文本框
    private static void replaceInXslfTextShape(XSLFTextShape textShape, ReplaceData replaceData, ReplaceConfig config) {
        List<XSLFTextParagraph> paragraphs = textShape.getTextParagraphs();
        for (XSLFTextParagraph para : paragraphs) {
            List<XSLFTextRun> runs = para.getTextRuns();
            for (XSLFTextRun run : runs) {
                String text = run.getRawText();
                if (StrUtil.isNotBlank(text)) {
                    ReplaceResult replaceResult = config.replace(text, replaceData);
                    if (replaceResult.isSuccess()) {
                        run.setText(replaceResult.getData());
                    }
                }
            }
        }
    }

    // 处理 PPTX 表格
    private static void replaceInXslfTable(XSLFTable table, ReplaceData replaceData, ReplaceConfig config) {
        for (XSLFTableRow row : table.getRows()) {
            for (XSLFTableCell cell : row.getCells()) {
                String text = cell.getText();
                if (StrUtil.isNotBlank(text)) {
                    ReplaceResult replaceResult = config.replace(text, replaceData);
                    if (replaceResult.isSuccess()) {
                        cell.clearText();
                        cell.setText(replaceResult.getData());
                    }
                }
            }
        }
    }

    // 处理 PPTX 组合形状
    private static void replaceInXslfGroup(XSLFGroupShape group, ReplaceData replaceData, ReplaceConfig config) {
        for (XSLFShape shape : group.getShapes()) {
            if (shape instanceof XSLFTextShape) {
                replaceInXslfTextShape((XSLFTextShape) shape, replaceData, config);
            } else if (shape instanceof XSLFTable) {
                replaceInXslfTable((XSLFTable) shape, replaceData, config);
            } else if (shape instanceof XSLFGroupShape) {
                replaceInXslfGroup((XSLFGroupShape) shape, replaceData, config);
            }
        }
    }

    // 处理 PPT 表格 (.ppt, HSLF)
    private static void replaceInHslfTable(HSLFTable table, ReplaceData replaceData, ReplaceConfig config) {
        int rows = table.getNumberOfRows();
        int cols = table.getNumberOfColumns();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                HSLFTableCell cell = table.getCell(r, c);
                if (cell == null) continue;
                String text = cell.getText();
                if (StrUtil.isNotBlank(text)) {
                    ReplaceResult replaceResult = config.replace(text, replaceData);
                    if (replaceResult.isSuccess()) {
                        cell.setText(replaceResult.getData());
                    }
                }
            }
        }
    }
}
