package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.RagFileType;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

public class RagFileUtil {
    public static RagFileType determineFileType(String filename) {
        if (filename == null || filename.isEmpty()) {
            return RagFileType.OTHER;
        }

        filename = filename.toLowerCase();

        if (filename.matches(".*\\.(md|mdx|docx|doc|xlsx|xls|ppt|pdf|txt|jpeg|jpg|png|tif|gif|csv|json|eml|htm|pptx)$")) {
            return RagFileType.SUPPORT;
        }

        if (filename.matches(".*\\.pdf$")) {
            return RagFileType.PDF;
        }

        if (filename.matches(".*\\.(eml|doc|docx|ppt|pptx|yml|xml|htm|json|csv|txt|ini|xls|xlsx|wps|rtf|hlp|pages|numbers|key|md|py|js|java|c|cpp|h|php|go|ts|sh|cs|kt|html|sql)$")) {
            return RagFileType.DOC;
        }

        if (filename.matches(".*\\.(wav|flac|ape|alac|wavpack|wv|mp3|aac|ogg|vorbis|opus|mp3)$")) {
            return RagFileType.AURAL;
        }

        if (filename.matches(".*\\.(jpg|jpeg|png|tif|gif|pcx|tga|exif|fpx|svg|psd|cdr|pcd|dxf|ufo|eps|ai|raw|wmf|webp|avif|apng|icon|ico|mpg|mpeg|avi|rm|rmvb|mov|wmv|asf|dat|asx|wvx|mpe|mpa|mp4)$")) {
            return RagFileType.VISUAL;
        }



        return RagFileType.OTHER;
    }

    // 根据determineFileType校验文件名，如果是RagFileType.OTHER则收集文件名称列表，并且如果名称列表不为空则返回错误
    public static CommonResponse<?> checkFilesType(List<String> fileNameList) {
        List<String> otherFileNameList = CollectionUtil.newArrayList();
        for (String fileName : fileNameList) {
            RagFileType fileType = determineFileType(fileName);
            if (fileType != RagFileType.SUPPORT) {
                otherFileNameList.add(fileName);
            }
        }
        if (CollectionUtil.isNotEmpty(otherFileNameList)) {
            return CommonResponse.errorMsg("文件类型不支持：" + String.join(",", otherFileNameList));
        }
        return CommonResponse.success();
    }

    // 判断是否为doc文件
    public static boolean isDoc(String filename) {
        return filename != null && filename.toLowerCase().endsWith(".doc") && !filename.toLowerCase().endsWith(".docx");
    }

    // 判断是否为docx文件
    public static boolean isDocx(String filename) {
        return filename != null && filename.toLowerCase().endsWith(".docx");
    }

}
