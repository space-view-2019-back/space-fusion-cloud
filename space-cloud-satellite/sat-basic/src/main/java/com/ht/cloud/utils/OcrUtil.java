package com.ht.cloud.utils;

import net.sourceforge.tess4j.ITessAPI;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;

import java.io.File;
import java.io.IOException;

public class OcrUtil {

    public static void main(String[] args) throws IOException {
//        File file = new File("F:\\秘钥表\\新建文件夹\\驭星2021年8月份秘钥表.txt");
//        Integer a = getFileSize(file);
//        System.out.println(a);

        File imageFile = new File("D:\\111\\data_handle\\image.png");

        ITesseract instance = new Tesseract();
        // 设置语言包路径（需要提前下载 chi_sim.traineddata 到该路径）
        instance.setDatapath("D:\\sat_work\\space-fusion-cloud\\space-cloud-satellite\\sat-basic\\src\\main\\resources\\tessdata");
        instance.setLanguage("eng");

        try {
            String result = instance.doOCR(imageFile);
            System.out.println("识别结果：\n" + result);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

}
