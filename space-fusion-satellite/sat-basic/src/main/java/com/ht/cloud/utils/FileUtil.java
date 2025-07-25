package com.ht.cloud.utils;

import com.ht.cloud.model.entity.BSecretkey;
import org.apache.commons.io.FileUtils;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

public class FileUtil {

    /**
     * 校验文件是否已存在,存在返回true,不存在返回false
     *
     * @param filePath
     * @return
     */
    public static Boolean fileExists(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            // 如果存在输出结果
            return false;
        } else {
            return true;
        }
    }

    /**
     * 将list按行写入到txt文件中
     *
     * @param secretkeys
     * @param path
     * @throws Exception
     */
    public static void writeFileContext(List<BSecretkey> secretkeys, String path) throws Exception {
        File file = new File(path);
        // 如果没有文件就创建
        if (!file.isFile()) {
            file.createNewFile();
        }
        BufferedWriter writer = new BufferedWriter(new FileWriter(path));
        writer.write("年       月   日    密钥" + "\n");
        for (BSecretkey secretkey : secretkeys) {
            String time = secretkey.getEffectiveTime().toString();
            String year = time.substring(0, 4);
            String mouth = time.substring(5, 7);
            String day = time.substring(8, 10);
            String key = secretkey.getSecretkey();
            writer.write(year + "   " + mouth + "   " + day + "   " + key + "\n");
        }
        writer.close();
    }

    /**
     * 获取文件MD5
     *
     * @param path 文件路径
     * @return
     */
    public static String getMD5(String path) {
        StringBuffer sb = new StringBuffer("");
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.update(FileUtils.readFileToByteArray(new File(path)));
            byte b[] = md.digest();
            int d;
            for (int i = 0; i < b.length; i++) {
                d = b[i];
                if (d < 0) {
                    d = b[i] & 0xff;
                    // 与上一行效果等同
                    // i += 256;
                }
                if (d < 16)
                    sb.append("0");
                sb.append(Integer.toHexString(d));
            }
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return sb.toString();
    }

    /**
     * 根据java.io.*的流获取文件大小
     *
     * @param file
     */
    public static Integer getFileSize(File file) throws IOException {
        FileInputStream fis = null;
        try {
            if (file.exists() && file.isFile()) {
                String fileName = file.getName();
                fis = new FileInputStream(file);
//                System.out.println("文件"+fileName+"的大小是："+fis.available()+"(Byte)="+fis.available()+"(B)");
                return fis.available();
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (null != fis) {
                try {
                    fis.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return fis.available();
    }


    public static void main(String[] args) throws IOException {
        File file = new File("F:\\秘钥表\\新建文件夹\\驭星2021年8月份秘钥表.txt");
        Integer a = getFileSize(file);
        System.out.println(a);
    }
}
