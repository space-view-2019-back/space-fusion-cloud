package com.sf.suite.handle;

import cn.hutool.core.util.StrUtil;
import com.sf.suite.config.ReplaceConfig;
import com.sf.suite.config.ReplaceData;
import com.sf.suite.config.ReplaceResult;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.poifs.filesystem.FileMagic;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.apache.poi.xwpf.usermodel.*;

import java.io.*;
import java.nio.file.Path;
import java.util.List;

public class OfficeWord {
    public static void replace(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws Exception {
        InputStream in = FileMagic.prepareToCheckMagic(
                new FileInputStream(src.toFile()));
        FileMagic fm = FileMagic.valueOf(in);

       switch (fm) {
           case OOXML -> {
               replaceDocx(src, dst, replaceData, config);
           }
           case OLE2 -> {
               replaceDoc(src, dst, replaceData, config);
           }
           default -> {
               //不需要额外处理
               System.out.println();
           }
       }
    }

    // DOC：简单范围替换（老格式能力有限）
    private static void replaceDoc(Path src, Path dst, ReplaceData replaceData, ReplaceConfig config) throws Exception {
        try (InputStream is = new FileInputStream(src.toFile());
             HWPFDocument doc = new HWPFDocument(is)) {

            // 先匹配并打印（DOC格式简单处理）
            Range r = doc.getRange();
            String text = r.text();

            if (StrUtil.isNotBlank(text)) {
                ReplaceResult replaceResult = config.replace(text, replaceData);
                if (replaceResult.isSuccess()) {
                    replaceData.getReplaceHistory().forEach((key, val) -> {
                        r.replaceText(val, key);
                    });
                    try (OutputStream os = new FileOutputStream(dst.toFile())) {
                        doc.write(os);
                    }
                }
            }
        }
    }

    // DOCX：解决跨 run 拆词问题，整体拼接后再全量替换再拆回（保留格式）
    private static void replaceDocx(Path src, Path dst, ReplaceData replaceData, ReplaceConfig config) throws Exception {
        try (InputStream is = new FileInputStream(src.toFile());
             XWPFDocument docx = new XWPFDocument(is)) {

            // 段落文本替换
            for (XWPFParagraph p : docx.getParagraphs()) {
                replaceInFullParagraph(p, replaceData, config);
            }
            // 表格内段落文本替换
            for (XWPFTable t : docx.getTables()) {
                for (XWPFTableRow row : t.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph p : cell.getParagraphs()) {
                            replaceInFullParagraph(p, replaceData, config);
                        }
                    }
                }
            }
            // 页眉段落文本替换
            for (XWPFHeader h : docx.getHeaderList()) {
                for (XWPFParagraph p : h.getParagraphs()) {
                    replaceInFullParagraph(p, replaceData, config);
                }
            }
            // 页脚段落文本替换
            for (XWPFFooter f : docx.getFooterList()) {
                for (XWPFParagraph p : f.getParagraphs()) {
                    replaceInFullParagraph(p, replaceData, config);
                }
            }

            if (replaceData.hasData()) {
                try (OutputStream os = new FileOutputStream(dst.toFile())) {
                    docx.write(os);
                }
            }
        }
    }

    // 跨 run 组装全文本进行批量替换，避免单词被拆开
    private static void replaceInFullParagraph(XWPFParagraph paragraph, ReplaceData replaceData, ReplaceConfig config) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs == null || runs.size() == 0) return;

        // 拼接所有run文本和分割点
        StringBuilder full = new StringBuilder();
        int[] runIdx = new int[runs.size() + 1];
        for (int i = 0; i < runs.size(); i++) {
            String t = runs.get(i).getText(0);
            runIdx[i] = full.length();
            if (t != null) full.append(t);
        }
        runIdx[runs.size()] = full.length();

        String original = full.toString();
        if (StrUtil.isNotBlank(original)) {
            ReplaceResult replaceResult = config.replace(original, replaceData);
            if (replaceResult.isSuccess()) {
                // 按原 run 结构重新分配文本
                String replaced = replaceResult.getData();
                int curr = 0;
                for (int i = 0; i < runs.size(); i++) {
                    XWPFRun run = runs.get(i);
                    int len = runIdx[i+1] - runIdx[i];
                    String next = "";
                    if (curr < replaced.length() && len > 0) {
                        // 截取对应长度
                        int end = Math.min(curr + len, replaced.length());
                        next = replaced.substring(curr, end);
                        curr += (end - curr);
                    }
                    run.setText(next, 0);
                }
                // 处理最后run数少于文本长度时（追加到最后一个run）
                if (curr < replaced.length() && runs.size() > 0) {
                    XWPFRun lastRun = runs.get(runs.size() - 1);
                    String orig = lastRun.getText(0);
                    if(orig == null) orig = "";
                    lastRun.setText(orig + replaced.substring(curr), 0);
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String path = "D:\\document\\satellite\\irss\\"+"IRSS-1卫星遥测数据格式约定20240925(公开）.docx";
        File file = new File(path);
        try (InputStream is = new FileInputStream(file);
             HWPFDocument doc = new HWPFDocument(is)) {

            // 先匹配并打印（DOC格式简单处理）
            Range r = doc.getRange();
            String text = r.text();


        }


    }

}
