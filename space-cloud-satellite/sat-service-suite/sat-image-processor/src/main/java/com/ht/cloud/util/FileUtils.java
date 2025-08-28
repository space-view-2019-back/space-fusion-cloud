package com.ht.cloud.util;

import cn.hutool.core.io.FileUtil;

import java.io.File;

public class FileUtils extends FileUtil {

    public static void checkFolder(String folderPath) {
        File file = new File(folderPath);
        if (!file.exists()) {
            file.mkdirs();
        }
        FileUtil.clean(file);
    }
}
