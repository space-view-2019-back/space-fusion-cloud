package com.sf.core.utils;


import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: File工具类
 * @author: JiachengLai
 * @create: 2022-04-26
 **/

public class FileUtil extends cn.hutool.core.io.FileUtil {

    /**
     * 获取某文件夹中的文件
     *
     * @param folderPath 文件夹路径
     */
    public static List<File> listFilesDeeply(String folderPath) {
        List<File> fileList = new ArrayList<>();
        File folder = new File(folderPath);
        File[] files = folder.listFiles();
        for (File file : files) {
            if (file.isDirectory()) {
                fileList.addAll(listFilesDeeply(file.getPath()));
            } else {
                fileList.add(file);
            }
        }
        return fileList;
    }

    /**
     * 获取某文件夹中的文件
     *
     * @param folderPath 文件夹路径
     * @param regex      匹配文件的正则
     */
    public static List<File> listFilesDeeply(String folderPath, String regex) {
        return listFilesDeeply(folderPath).stream()
                .filter(e -> RegexUtil.test(e.getName(), regex))
                .collect(Collectors.toList());
    }

    /**
     * 获取某文件夹中的文件（浅搜索）
     *
     * @param folderPath 文件夹路径
     */
    public static List<File> listFiles(String folderPath) {
        File folder = new File(folderPath);
        return Arrays.stream(folder.listFiles())
                .filter(File::isFile)
                .collect(Collectors.toList());
    }

}
