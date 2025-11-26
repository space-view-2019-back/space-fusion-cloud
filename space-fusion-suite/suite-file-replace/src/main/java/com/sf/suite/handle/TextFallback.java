package com.sf.suite.handle;

import com.sf.suite.config.ReplaceConfig;
import com.sf.suite.config.ReplaceData;
import com.sf.suite.config.ReplaceResult;
import com.sf.suite.util.CharsetDetectorUtil;

import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.rtf.RTFEditorKit;
import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 文本文件关键词替换工具
 */
public class TextFallback {

    public static void replaceTextFile(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws IOException {
        Charset charset = CharsetDetectorUtil.detectEncoding(src.toFile());

        List<String> lines = new ArrayList<>();
        // 读取文件
        try (BufferedReader reader = Files.newBufferedReader(src, charset)) {
            String line;
            while ((line = reader.readLine()) != null) {
                ReplaceResult replaceResult =   config.replace(line, replaceData);
                if(replaceResult.isSuccess()){
                    lines.add(replaceResult.getData());
                }else{
                    lines.add(line);
                }
            }
        }
        if (replaceData.hasData()) {
            // 写入文件
            try (BufferedWriter writer = Files.newBufferedWriter(dst, charset)) {
                for (int i = 0; i < lines.size(); i++) {
                    writer.write(lines.get(i));
                    if (i < lines.size() - 1) {
                        writer.newLine();
                    }
                }
            }
        }
    }


    /**
     * RTF 文件特殊处理
     */
    public static void replaceRtfFile(ReplaceData replaceData, Path src, Path dst, ReplaceConfig config) throws Exception {
        // 1. 读取 RTF
        RTFEditorKit kit = new RTFEditorKit();
        DefaultStyledDocument doc = new DefaultStyledDocument();
        try (InputStream in = new FileInputStream(src.toFile())) {
            kit.read(in, doc, 0);
        }

        // 2. 取出纯文本内容
        String text = doc.getText(0, doc.getLength());
        ReplaceResult replaceResult = config.replace(text, replaceData);
        if (replaceResult.isSuccess()) {
            // 4. 写回 RTF 文件
            doc.remove(0, doc.getLength());
            doc.insertString(0, replaceResult.getData(), null);
            try (OutputStream out = new FileOutputStream(dst.toFile())) {
                kit.write(out, doc, 0, doc.getLength());
            }

        }
    }



}
