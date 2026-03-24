package com.ht.cloud.utils;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * ZIP 解压工具类，基于 Apache Commons Compress（{@link ZipArchiveInputStream}）。
 * <ul>
 *   <li>自动处理 GBK（Windows 默认）与 UTF-8 文件名编码，防止中文乱码。</li>
 *   <li>检测加密条目并抛出 {@link IllegalArgumentException} 提示不支持带密码的压缩包。</li>
 *   <li>解压结果写入独立临时目录，调用方须在使用完毕后通过 {@link #cleanupExtractedFile} 清理。</li>
 * </ul>
 */
@Slf4j
public class ZipDecompressUtil {

    /**
     * 从 ZIP 中解压出的单个文件描述。
     */
    @Getter
    public static class ExtractedFile {
        /** 加了知识库前缀的完整文件名，如 {@code [知识库名]文档.pdf} */
        private final String fileName;
        /** 原始文件名（不含前缀、不含目录路径） */
        private final String originalFileName;
        /** 解压后写入的临时 {@link File} */
        private final File tempFile;
        /** 临时文件所在目录（清理时一并删除） */
        private final Path tempDir;

        public ExtractedFile(String fileName, String originalFileName, File tempFile, Path tempDir) {
            this.fileName = fileName;
            this.originalFileName = originalFileName;
            this.tempFile = tempFile;
            this.tempDir = tempDir;
        }
    }

    /**
     * 仅列举 ZIP 内的文件名（含扩展名，不含目录层级）。
     * <p>若检测到加密条目，立即抛出 {@link IllegalArgumentException}，不再继续遍历。</p>
     *
     * @param zipInputStream ZIP 文件输入流（调用方负责关闭）
     * @return 文件名列表（目录条目已跳过）
     * @throws IOException              IO 异常
     * @throws IllegalArgumentException 若压缩包含有密码保护的条目
     */
    public static List<String> listZipEntryNames(InputStream zipInputStream) throws IOException {
        List<String> names = new ArrayList<>();
        // encoding="GBK"：兼容 Windows zip（若条目有 UTF-8 标志位则自动优先使用 UTF-8）
        try (ZipArchiveInputStream zais = new ZipArchiveInputStream(
                new BufferedInputStream(zipInputStream), "GBK", true)) {
            ZipArchiveEntry entry;
            while ((entry = zais.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                if (entry.getGeneralPurposeBit().usesEncryption()) {
                    throw new IllegalArgumentException("不支持带密码的压缩包，请解压后重新上传");
                }
                String fileName = extractFileName(entry.getName());
                if (!fileName.isEmpty()) {
                    names.add(fileName);
                }
            }
        }
        return names;
    }

    /**
     * 解压 ZIP 压缩包，将每个文件条目写入独立的临时目录，并附加知识库名前缀。
     * <p>若检测到加密条目，已解压的临时文件会先被清理，再抛出 {@link IllegalArgumentException}。</p>
     *
     * @param zipInputStream ZIP 文件输入流（调用方负责关闭）
     * @param datasetName    知识库名称，用于给文件名添加 {@code [datasetName]} 前缀
     * @return 解压结果列表；调用方须在使用完毕后调用 {@link #cleanupExtractedFile} 清理每一项
     * @throws IOException              IO 异常
     * @throws IllegalArgumentException 若压缩包含有密码保护的条目
     */
    public static List<ExtractedFile> extractZip(InputStream zipInputStream, String datasetName) throws IOException {
        List<ExtractedFile> results = new ArrayList<>();
        try (ZipArchiveInputStream zais = new ZipArchiveInputStream(
                new BufferedInputStream(zipInputStream), "GBK", true)) {
            ZipArchiveEntry entry;
            while ((entry = zais.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                if (entry.getGeneralPurposeBit().usesEncryption()) {
                    results.forEach(ZipDecompressUtil::cleanupExtractedFile);
                    throw new IllegalArgumentException("不支持带密码的压缩包，请解压后重新上传");
                }
                String originalFileName = extractFileName(entry.getName());
                if (originalFileName.isEmpty()) {
                    continue;
                }
                String fileNameWithPrefix = "[" + datasetName + "]" + originalFileName;
                Path tempDir = Files.createTempDirectory("ragflow-zip-" + UUID.randomUUID());
                Path tempFilePath = tempDir.resolve(fileNameWithPrefix);
                // 直接从流中拷贝当前条目内容到临时文件
                Files.copy(zais, tempFilePath);
                log.debug("ZIP 解压条目: {} -> {}", entry.getName(), tempFilePath);
                results.add(new ExtractedFile(fileNameWithPrefix, originalFileName,
                        tempFilePath.toFile(), tempDir));
            }
        }
        return results;
    }

    /**
     * 清理单个 {@link ExtractedFile} 对应的临时文件和临时目录。
     */
    public static void cleanupExtractedFile(ExtractedFile ef) {
        if (ef == null) {
            return;
        }
        try {
            if (ef.getTempFile() != null && ef.getTempFile().exists()) {
                if (!ef.getTempFile().delete()) {
                    log.warn("删除解压临时文件失败: {}", ef.getTempFile().getAbsolutePath());
                }
            }
        } catch (Exception e) {
            log.warn("删除解压临时文件异常: {}", ef.getTempFile(), e);
        }
        try {
            if (ef.getTempDir() != null) {
                Files.deleteIfExists(ef.getTempDir());
            }
        } catch (Exception e) {
            log.warn("删除解压临时目录异常: {}", ef.getTempDir(), e);
        }
    }

    // -------------------------------------------------------------------------
    // 内部工具
    // -------------------------------------------------------------------------

    /**
     * 从带路径的条目名中取出文件名部分（兼容 {@code /} 和 {@code \} 分隔符）。
     */
    private static String extractFileName(String entryName) {
        int lastSlash = Math.max(entryName.lastIndexOf('/'), entryName.lastIndexOf('\\'));
        return lastSlash >= 0 ? entryName.substring(lastSlash + 1).trim() : entryName.trim();
    }
}
