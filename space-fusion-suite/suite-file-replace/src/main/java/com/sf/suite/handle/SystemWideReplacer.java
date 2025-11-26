package com.sf.suite.handle;

import cn.hutool.core.io.FileUtil;
import com.sf.suite.config.*;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * 全盘文件扫描和关键词替换工具
 * 支持：
 * 1. 扫描所有磁盘驱动器
 * 2. 文件内容替换
 * 3. 文件名替换
 * 4. 详细日志记录
 * 5. 安全检查和排除机制
 */
@Slf4j
public class SystemWideReplacer {

    private static final Set<String> POI_WORD = Set.of("doc", "docx");
    private static final Set<String> POI_EXCEL = Set.of("xls", "xlsx");
    private static final Set<String> POI_PPT = Set.of("ppt", "pptx", "pps", "ppsx");
    private static final Set<String> TEXTUAL = Set.of("txt");


    private final ReplaceConfig config;
    private final ReplacementLogger logger;

    public SystemWideReplacer(ReplaceConfig config) {
        this.config = config;
        this.logger = new ReplacementLogger(config.getLogFile());
    }

    /**
     * 执行全盘扫描和替换
     */
    public void executeReplace() {
        logger.logInfo("==================== Start  ExecuteReplace====================");
        try {
            // 获取所有可用驱动器
            List<Path> drives = getAvailableDrives();
            logger.logInfo("Drives Length " + drives.size() + " : " + drives);

            // 遍历每个驱动器
            for (Path drive : drives) {
                logger.logInfo("Scan drive: " + drive);
                scanAndReplace(drive);
                logger.end();
            }
        } catch (Exception e) {
            log.error("执行过程中发生错误: {} ", e.getMessage(), e);

        }
    }

    public void executeRollback(String filePath) {
        log.info("==================== Start  ExecuteRollback====================");
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            log.error("文件不存在: {}", filePath);
            return;
        }
        AtomicInteger count = new AtomicInteger(0);
        List<RollbackData> rollbackDatas = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains(ReplacementLogger.EXT_KEY)) {
                    RollbackData rollbackData = new RollbackData(count.incrementAndGet());
                    rollbackData.setReplaceData(ReplaceData.getAesJson(line.split(ReplacementLogger.EXT_KEY)[1]));
                    rollbackDatas.add(rollbackData);
                }
            }
            rollbackDatas.stream().sorted(Comparator.comparing(RollbackData::getIdx).reversed()).forEach(rollbackData -> {
                ReplaceData replaceData = rollbackData.getReplaceData();
                File file = new File(replaceData.getCurFilePath());
                if (!file.exists()) {
                    logger.logInfo(String.format("Scr File Missing: %s,Rollback Fail.", replaceData.getCurFilePath()));
                    return;
                }
                Path processedFile = file.toPath();
                if (rollbackData.getReplaceData().isContentError()) {
                    ReplaceData handleFileContentResult = handleFileContent(processedFile, FileUtil.getName(replaceData.getCurFilePath()));
                    if (handleFileContentResult.hasData()) {
                        //内容替换后
                        try {
                            Files.move(handleFileContentResult.getDst(), processedFile, StandardCopyOption.REPLACE_EXISTING);
                        } catch (Exception e) {
                            logger.errorMsg("File Content Rollback Fail. "+processedFile);
                        }
                    }
                } else {
                    handleFileName(processedFile, FileUtil.getName((replaceData.getCurFilePath())));
                }
                logger.logInfo(String.format("Rollback Success，Seq: %s", rollbackData.getIdx()));
            });
           log.info("==================== ExecuteRollback Finish, Rollback {} File  ====================",rollbackDatas.size());
        } catch (IOException e) {
            logger.errorMsg("Read File Fail. "+filePath);
        }
    }

    /**
     * 获取所有可用的驱动器（跳过R S T V W X Y几个驱动）
     */
    private List<Path> getAvailableDrives() {
        List<Path> drives = new ArrayList<>();
        // 需跳过的驱动字母
        Set<Character> skipDrives = new HashSet<>(Arrays.asList('R', 'S', 'T', 'V', 'W', 'X', 'Y'));
        // Windows 系统
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            for (char c = 'A'; c <= 'Z'; c++) {
                if (skipDrives.contains(c)) {
                    continue;
                }
                Path drive = Paths.get(c + ":\\");
                if (Files.exists(drive) && Files.isDirectory(drive)) {
                    drives.add(drive);
                }
            }
        } else {
            // Linux/Unix 系统
            File[] roots = File.listRoots();
            for (File root : roots) {
                drives.add(root.toPath());
            }
        }

        return drives;
    }

    /**
     * 扫描并替换指定路径下的文件
     */
    private void scanAndReplace(Path root) {
        try {
            Files.walkFileTree(root, new HashSet<>(),
                    config.getMaxDepth(),
                    new SimpleFileVisitor<Path>() {
                        @Override
                        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                            // 检查是否应该排除此目录
                            if (shouldExcludeDirectory(dir)) {
                                logger.logDebug("Exclude_Directory: " + dir);
                                return FileVisitResult.SKIP_SUBTREE;
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                            try {
                                processFile(file);
                            } catch (Exception e) {
                                logger.errorMsg("Handle File Fail: "+file.getFileName() +",Exception"+e.getMessage());
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFileFailed(Path file, IOException exc) {
                            // 如果是权限问题，记录并继续
                            if (exc instanceof AccessDeniedException) {
                                logger.errorMsg("AccessDeniedException，Skip: " + file);
                            } else {
                                logger.errorMsg("Access File Error:: " + file);
                            }
                            return FileVisitResult.CONTINUE;
                        }
                    });
        } catch (IOException e) {
            log.error("Scan File Exception: {} - {}", root, e.getMessage(), e);
        }
    }

    /**
     * 处理单个文件
     */
    private void processFile(Path processedFile) throws Exception {
        log.info("Handle File {}", processedFile);
        String fileName = processedFile.getFileName().toString();
        //临时文件不处理
        if(fileName.startsWith("~$")){
            return;
        }
        // 检查文件扩展名是否支持
        String ext = getExtension(fileName);
        boolean isSupportedFormat = isSupported(ext);
        if (!isSupportedFormat) {
            return;
        }
        checkMemoryAndGC();
        ReplaceData handleFileContentResult = handleFileContent(processedFile, fileName);
        if (handleFileContentResult.hasData()) {
            logger.error(handleFileContentResult);
            //内容替换后
            Files.move(handleFileContentResult.getDst(), processedFile, StandardCopyOption.REPLACE_EXISTING);
        }

        ReplaceData handleFileNameResult = handleFileName(processedFile, fileName);
        if (handleFileNameResult.hasData()) {
            logger.error(handleFileNameResult);
        }

    }

    private static final long ONE_GB = 1024L * 1024L * 800L;

    private static void checkMemoryAndGC() {
        Runtime runtime = Runtime.getRuntime();
        long total = runtime.totalMemory();
        long free = runtime.freeMemory();
        long used = total - free;
        System.out.println("Used Memory: " + used / (1024 * 1024) + " MB");
        if (used > ONE_GB) {
            System.out.println("Memory > 1GB, running GC...");
            System.gc();
        }
    }

    private ReplaceData handleFileContent(Path src, String fileName) {
        String ext = getExtension(fileName);
        Path dst = src.getParent().resolve("replace_" + fileName);
        ReplaceData replaceData = ReplaceData.contentError(src.toString());
        replaceData.setDst(dst);
        try {
            if (POI_WORD.contains(ext)) {
                OfficeWord.replace(replaceData, src, dst, config);
            } else if (POI_EXCEL.contains(ext)) {
                OfficeExcel.replace(replaceData, src, dst, config);
            } else if (POI_PPT.contains(ext)) {
                OfficePpt.replace(replaceData, src, dst, config);
            } else if ("rtf".equals(ext)) {
                TextFallback.replaceRtfFile(replaceData, src, dst, config);
            } else if (TEXTUAL.contains(ext)) {
                TextFallback.replaceTextFile(replaceData, src, dst, config);
            } else {
                log.error("不支持的文件格式: " + ext);
            }
        } catch (Exception e) {
              logger.errorMsg(String.format("Reading File Content : %s, Exception ：%s ",fileName,e.getMessage() ));
        }
        return replaceData;
    }


    private ReplaceData handleFileName(Path processedFile, String fileName) {
        ReplaceData replaceData = ReplaceData.nameError(fileName);
        ReplaceResult replaceResult = config.replace(fileName, replaceData);
        if (replaceResult.isSuccess()) {
            Path newFilePath = processedFile.getParent().resolve(replaceResult.getData());
            replaceData.setCurFilePath(newFilePath.toString());
            try {
                Files.move(processedFile, newFilePath, StandardCopyOption.ATOMIC_MOVE);
                replaceData.getReplaceHistory().clear();
                replaceData.putData(replaceData.getCurFilePath(), processedFile.toString());
            } catch (Exception e) {
                logger.logInfo("File ReName Error： " + fileName);
            }

        }
        return replaceData;
    }


    /**
     * 检查目录是否应该被排除
     */
    private boolean shouldExcludeDirectory(Path dir) {
        String dirStr = dir.toString();
        // 检查排除列表
        for (String excluded : config.getExcludedDirs()) {
            if (dirStr.contains(excluded)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断文件格式是否支持
     */
    private boolean isSupported(String ext) {
        return POI_WORD.contains(ext) || POI_EXCEL.contains(ext) ||
                POI_PPT.contains(ext) || TEXTUAL.contains(ext);
    }

    /**
     * 获取文件扩展名
     */
    private String getExtension(String fileName ) {
        return  FileUtil.getSuffix(fileName);
    }

    /**
     * 命令行入口
     */
    public static void main(String[] args) {
        try {
            ReplaceConfig config = new ReplaceConfig(false);
//            ReplaceConfig config = new ReplaceConfig(true);
            // 执行替换
            SystemWideReplacer replacer = new SystemWideReplacer(config);
            if (config.isRollback()) {
                replacer.executeRollback("D:\\work2025\\space-fusion-cloud\\" + "20251104_183519_replacement_log.txt");
            } else {
                replacer.executeReplace();
            }
            // 输出结果
            System.out.println("详细日志已保存到: " + config.getLogFile());
        } catch (Exception e) {
            System.err.println("错误: " + e.getMessage());
        }
    }

}
