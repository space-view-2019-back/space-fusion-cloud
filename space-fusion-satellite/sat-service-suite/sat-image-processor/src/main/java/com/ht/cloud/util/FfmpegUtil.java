package com.ht.cloud.util;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class FfmpegUtil {

    static String FFMPEG_MP4_FMT = "ffmpeg -y -i %s -r 1 %s";

    public static boolean transferMp4(String infile, String outfile) {
        String command = String.format(FFMPEG_MP4_FMT, infile, outfile);
        return execProcess(command, "transferMp4");
    }

    private static Boolean execProcess(String command, String type) {
        try {
            Runtime rt = Runtime.getRuntime();
            Process proc = rt.exec(command);
            proc.waitFor();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return false;
        }
        return true;
    }

    static String EXTRACT_PNG_FMT = "ffmpeg -i %s -y -f image2 -t 1 %s";

    public static boolean extractPng(String infile, String outfile) {
        String command = String.format(FFMPEG_MP4_FMT, infile, outfile);
        return execProcess(command, "extractPng");
    }

    static String MERGE_AVI_FMT = "ffmpeg -r 20 -i %s %s";

    public static boolean mergeAvi(String regexp, String outfile) {
        String command = String.format(MERGE_AVI_FMT, regexp, outfile);
        return execProcess(command, "mergeAvi");
    }

    public static boolean test() {
        return execProcess("ffmpeg -version", "test");
    }

}
