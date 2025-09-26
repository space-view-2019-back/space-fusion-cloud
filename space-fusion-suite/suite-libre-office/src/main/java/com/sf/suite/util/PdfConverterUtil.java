package com.sf.suite.util;

import com.sf.core.utils.FileUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class PdfConverterUtil {

    /**
     * 将 PDF 文件的每一页转换为图片 (兼容 PDFBox 3.x)
     * @param pdfFile 输入的 PDF 文件
     * @param dpi 清晰度，例如 150
     * @return 返回生成的图片文件路径列表
     * @throws IOException
     */
    public static File convert(File pdfFile, int dpi) throws IOException {
        List<File> imageFiles = new ArrayList<>();
        File outputDir = new File(pdfFile.getParent(), FileUtil.getPrefix(pdfFile.getName()));
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }
        // --- 这是关键的修改点 ---
        // 使用 Loader.loadPDF() 而不是 PDDocument.load()
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            String outputFileNamePrefix = pdfFile.getName().replace(".pdf", "");
            log.info("预计生成 {} 张图片",document.getNumberOfPages());
            for (int page = 0; page < document.getNumberOfPages(); ++page) {
                BufferedImage bim = pdfRenderer.renderImageWithDPI(page, dpi, ImageType.RGB);
                File outputFile = new File(outputDir, String.format("%s_page_%d.png", outputFileNamePrefix, page + 1));
                ImageIO.write(bim, "png", outputFile);
                imageFiles.add(outputFile);
                log.info("成功将第 {} 页保存为图片:{}", page + 1, outputFile.getAbsolutePath());
            }
        }
        return outputDir;
    }

    public static void main(String[] args) {
        String rootPath = "D:\\document\\satellite\\irss\\" ,filePath1 = rootPath+"IRSS-1卫星遥控指令及发送要求20240925（公开）.doc" ,filePath2 = rootPath+"TRNS_IRSS-1卫星遥控指令及发送要求20240925（公开）.pdf";
        File pdfFile = new File(filePath2);
        File imageOutputDir = new File(rootPath+"images");

        if (!pdfFile.exists()) {
            System.err.println("错误: PDF 文件未找到! 请检查路径: " + pdfFile.getAbsolutePath());
            return;
        }
        try {
            File file = convert(pdfFile, 150);
            System.out.println("所有图片已生成，共 " + file.listFiles().length + " 张。");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
