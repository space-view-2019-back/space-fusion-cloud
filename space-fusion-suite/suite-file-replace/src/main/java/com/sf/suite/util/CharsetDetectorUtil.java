package com.sf.suite.util;

import org.mozilla.universalchardet.UniversalDetector;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class CharsetDetectorUtil {

    public static Charset detectEncoding(File file) throws IOException {
        // 先尝试 BOM 检测
        Charset bomCharset = detectBomEncoding(file);
        if (bomCharset != null) return bomCharset;

        // 再用 UniversalDetector 猜测
        try (InputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[4096];
            UniversalDetector detector = new UniversalDetector(null);
            int n;
            while ((n = fis.read(buf)) > 0 && !detector.isDone()) {
                detector.handleData(buf, 0, n);
            }
            detector.dataEnd();
            String enc = detector.getDetectedCharset();
            detector.reset();
            if (enc != null) {
                return Charset.forName(enc);
            } else {
                return StandardCharsets.UTF_8; // 默认 UTF-8
            }
        }
    }

    // 内嵌的 BOM 检测
    private static Charset detectBomEncoding(File file) throws IOException {
        try (InputStream is = new FileInputStream(file)) {
            byte[] bom = new byte[4];
            int n = is.read(bom, 0, 4);
            if (n >= 3 && bom[0] == (byte)0xEF && bom[1] == (byte)0xBB && bom[2] == (byte)0xBF)
                return StandardCharsets.UTF_8;
            if (n >= 2 && bom[0] == (byte)0xFE && bom[1] == (byte)0xFF)
                return StandardCharsets.UTF_16BE;
            if (n >= 2 && bom[0] == (byte)0xFF && bom[1] == (byte)0xFE)
                return StandardCharsets.UTF_16LE;
        }
        return null;
    }
}
