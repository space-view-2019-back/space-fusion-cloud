package com.ht.cloud.thread;

import com.ht.cloud.model.bo.FfpConfigEntity;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.FileUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
public class FileMonitorThread implements Runnable {
    private final Path sourceDir;
    private final Path targetDir;
    private volatile boolean running = true;

    // 用于记录正在处理的文件，防止 CREATE 和 MODIFY 事件重复触发任务
    private final Set<Path> processingFiles = ConcurrentHashMap.newKeySet();

    public FileMonitorThread(FfpConfigEntity config) {
        this.sourceDir = Paths.get(config.getSource());
        this.targetDir = Paths.get(config.getTarget());
    }

    public void stop() {
        this.running = false;
    }

    @Override
    public void run() {
        try (WatchService watchService = FileSystems.getDefault().newWatchService()) {
            // 监听创建和修改事件
            sourceDir.register(watchService, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY);

            log.info("ZIP 监控已启动: {}", sourceDir);

            while (running) {
                WatchKey key = watchService.poll(1, TimeUnit.SECONDS);
                if (key == null) continue;

                for (WatchEvent<?> event : key.pollEvents()) {
                    Path fileName = (Path) event.context();
                    // 1. 后缀过滤：只处理 .zip 文件 (不区分大小写)
                    if (FileUtil.getSuffix(fileName.toString()).equals(".zip")) {
                        continue;
                    }

                    Path fullPath = sourceDir.resolve(fileName);

                    // 检查文件是否存在（防止瞬间创建又删除的情况）
                    if (!Files.exists(fullPath) || Files.isDirectory(fullPath)) {
                        continue;
                    }
                    // 2. 防止重复处理：如果该文件已经在监控队列中，则跳过
                    if (processingFiles.add(fullPath)) {
                        // 使用 JDK 21 虚拟线程处理耗时监听任务
                        Thread.ofVirtual().start(() -> processZipFile(fullPath));
                    }
                }

                if (!key.reset()) break;
            }
        } catch (IOException | InterruptedException e) {
            if (running) System.err.println("监控异常: " + e.getMessage());
        }
    }

    private void processZipFile(Path sourceFile) {
        try {
            log.info("检测到 ZIP 文件，开始监控写入进度: {}", sourceFile.getFileName());

            // 3. 等待文件写入完成（支持长达数小时的写入）
            if (waitForCompletion(sourceFile)) {
                Path targetFile = targetDir.resolve(sourceFile.getFileName());

                // 4. 执行移动
                Files.move(sourceFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
                log.info(">>> 成功输出并移动 ZIP 文件: {}", targetFile);
                VirtualThreadExecutorSingleton.getInstance().execute(new ZipFrameHandleThread(targetFile.toFile()));
            }
        } catch (IOException e) {
            System.err.println("处理文件失败 [" + sourceFile.getFileName() + "]: " + e.getMessage());
        } finally {
            // 处理完成后从集合中移除，允许后续再次接收同名文件
            processingFiles.remove(sourceFile);
        }
    }

    private boolean waitForCompletion(Path path) {
        long lastSize = -1;
        int stableCount = 0;
        // 连续 5 次检查（每次间隔 5 秒）大小不变且无进程占用，则认为完成
        final int REQUIRED_STABLE_CHECKS = 5;

        while (running) {
            try {
                if (!Files.exists(path)) return false;

                long currentSize = Files.size(path);
                boolean isLocked = isFileLockedByProcess(path);

                // 如果文件大小不为0，且大小没变，且没有进程在占用它
                if (currentSize > 0 && currentSize == lastSize && !isLocked) {
                    stableCount++;
                } else {
                    stableCount = 0; // 只要有一项不满足，重新计数
                }

                if (stableCount >= REQUIRED_STABLE_CHECKS) {
                    return true;
                }

                lastSize = currentSize;
                TimeUnit.SECONDS.sleep(5); // 每 5 秒检查一次
            } catch (IOException | InterruptedException e) {
                return false;
            }
        }
        return false;
    }

    /**
     * Linux 环境下检查文件是否被其他进程占用 (使用 lsof)
     */
    private boolean isFileLockedByProcess(Path path) {
        try {
            // 执行 lsof 查看是否有进程打开该文件
            ProcessBuilder pb = new ProcessBuilder("lsof", path.toAbsolutePath().toString());
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                // 如果能读到任何一行输出，说明有进程正占用该文件
                return reader.readLine() != null;
            } finally {
                process.destroy();
            }
        } catch (Exception e) {
            // 如果 Linux 环境没有 lsof 命令，此逻辑失效，返回 false 走大小判定逻辑
            return false;
        }
    }
}
