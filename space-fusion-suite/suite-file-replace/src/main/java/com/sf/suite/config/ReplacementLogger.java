package com.sf.suite.config;

import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 替换日志记录器
 */
@Data
@Slf4j
public class ReplacementLogger {

    public static String EXT_KEY = "@EXT_TEXT@";

    private final String logFile;

    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private final ConcurrentHashMap<Boolean, AtomicLong> logMap;

    public ReplacementLogger(String logFile) {
        this.logFile = LocalDateTimeUtil.format(LocalDateTime.now(), "yyyyMMdd_HHmmss_") + logFile;
        this.logMap = new ConcurrentHashMap<>();
        this.logMap.put(true, new AtomicLong(0));
        this.logMap.put(false, new AtomicLong(0));
    }

    public void logInfo(String message) {
        log.info(message);
        writeToFile("[INFO] " + message);
    }

    public void error(ReplaceData replaceData) {
        if (replaceData.hasData()) {
            writeToFile(EXT_KEY + replaceData.toAesJson());
            this.logMap.get(replaceData.isContentError()).incrementAndGet();
        }
    }

    public void errorMsg(String string) {
        log.error(string);
        writeToFile("[ERROR]" + string);
    }


    public void logDebug(String message) {
        log.debug(message);
    }

    public void end() {
        writeToFile(String.format("%s 共计 %s 个", "[异常文件名]", logMap.get(Boolean.FALSE).get()));
        writeToFile(String.format("%s 共计 %s 个", "[异常文件内容]", logMap.get(Boolean.TRUE).get()));
    }

    private void writeToFile(String message) {
        try (FileWriter fw = new FileWriter(logFile, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {
            out.println(sdf.format(new Date()) + message);
        } catch (IOException e) {
            log.error("Failed to write log file", e);
        }
    }


}