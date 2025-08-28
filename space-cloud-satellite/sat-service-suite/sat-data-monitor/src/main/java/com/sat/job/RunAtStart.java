package com.sat.job;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.*;
import cn.hutool.json.JSONUtil;
import com.sat.model.bo.DataFile;
import com.sat.model.bo.SatelliteConfig;
import com.sat.thread.UploadObsThread;
import com.sat.utils.RegexUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.File;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    private List<SatelliteConfig> handleSatelliteList = new ArrayList<>();
    private String DEF_DATE_REG = "202\\d{1}([|_]?)[0-1][0-9](.*?)\\d{2}(.*?)\\d{2}(.*?)\\d{2}(.*?)\\d{2}(.*?)";
    private Map<String, String> stationMap = new HashMap<>();
    private ExecutorService newCachedThreadPool = Executors.newCachedThreadPool();
    private ExecutorService newSingleThreadPool = Executors.newSingleThreadExecutor();
    private File threadPoolFile;
    private ConcurrentHashMap<String, Boolean> handleMarkMap = new ConcurrentHashMap<>();
    private Map<String, DataFile> fileCheckMap = new HashMap<>();


    @Override
    public void run(ApplicationArguments args) throws Exception {
        initSatelliteList();
        initStationMap();
        initLinkThreadPool();
    }

    /**
     * FTP 扫描文件
     */
    @Scheduled(cron = "0/30 * * * * ?")
    public void scanFtpFile() {
        for (int index = 0; index < handleSatelliteList.size(); index++) {
            SatelliteConfig satCfg = handleSatelliteList.get(index);
            String lockName = satCfg.getSatEnName() + "_" + index;
            if (ObjectUtil.isEmpty(handleMarkMap.get(lockName))) {
                newCachedThreadPool.execute(() -> {
                    try {
                        handleMarkMap.put(lockName, true);
                        startFileHandle(satCfg, satCfg.getSrcFilePath());
                    } catch (Exception e) {
                        log.error(e.getMessage(), e);
                    }
                    handleMarkMap.remove(lockName);
                });
            }
        }
    }


    private void startFileHandle(SatelliteConfig satCfg, String srcPath) {
        File rootFile = new File(srcPath);
        File[] files = rootFile.listFiles();
        if (ArrayUtil.isEmpty(files)) {
            return;
        }
        List<File> fileList = Arrays.asList(files);
        fileList.sort((a, b) -> a.lastModified() > b.lastModified() ? 0 : -1);
        fileList.forEach(srcFile -> {
            // 文件递归扫描
            if (srcFile.isDirectory()) {
                startFileHandle(satCfg, srcFile.getPath());
                return;
            }
            if (!srcFile.getName().matches(satCfg.getReg())) {
                return;
            }
            boolean isCompleteFile = false;
            DataFile dataFile = fileCheckMap.get(srcFile.getName());
            if (ObjectUtil.isEmpty(dataFile)) {
                dataFile = new DataFile(srcFile.getName(), srcFile.length(), 1);
                fileCheckMap.put(srcFile.getName(), dataFile);
            } else {
                if (dataFile.getCheckCount() >= 20) {
                    isCompleteFile = true;
                    fileCheckMap.remove(srcFile.getName());
                }
                if (srcFile.length() == dataFile.getFileLength()) {
                    dataFile.addCount();
                } else {
                    dataFile.clearCount(srcFile.length());
                }
            }
            log.info("{} 文件检查 {} 次", dataFile.getFileName(), dataFile.getCheckCount());
            if (!isCompleteFile) {
                return;
            }
            log.info("{}文件完整,开始处理>>>>{}", satCfg.getSatEnName(), dataFile.getFileName());
            if (srcFile.length() < satCfg.getMinByteLength()) {
                String errorFileName = "ERROR_" + srcFile.getName();
                log.info("{}文件小于{}M,重命名为：{}", srcFile.getName(), satCfg.getMinFileLength(), errorFileName);
                srcFile.renameTo(new File(srcFile.getParent() + File.separator + errorFileName));
                return;
            }

            /* 先看文件是否在文件过滤列表里面 */
            List<String> filterFileReg = satCfg.getFilterFileReg();
            if (CollectionUtil.isNotEmpty(filterFileReg)) {
                AtomicBoolean isFilter = new AtomicBoolean(false);
                String fileName = srcFile.getName();
                filterFileReg.forEach(filterReg -> {
                    if (fileName.contains(filterReg)) {
                        isFilter.set(true);
                        return;
                    }
                });
                if (isFilter.get() && StrUtil.isNotEmpty(satCfg.getFilterMovePath())) {
                    File moveFile = new File(satCfg.getFilterMovePath() + File.separator + srcFile.getName());
                    srcFile.renameTo(moveFile);
                    addObsThread(satCfg, moveFile, moveFile.getName());
                    return;
                }
            }
            // 文件时间获取
            LocalDateTime fileTime = null;
            if (1 == satCfg.getTimeType()) {
                fileTime = LocalDateTimeUtil.parse(RegexUtil.findString(DEF_DATE_REG, srcFile.getName()).replaceAll("_", ""),
                        "yyyyMMddHHmmss");
            } else {
                fileTime = new Timestamp(srcFile.lastModified()).toLocalDateTime();
            }
            String reFileName = srcFile.getName().replace("-", ""), obsDatName = reFileName;
            if (1 == satCfg.getFileReNameType()) {
                String stationCode = stationMap.get(srcFile.getName().split("_")[4].substring(0, 2));
                reFileName = String.format("%s_%s_SC_%s_00000_0001.dat", satCfg.getSatEnName(),
                        StrUtil.isEmpty(stationCode) ? String.format("%08d", 0) : stationCode,
                        LocalDateTimeUtil.format(fileTime, "yyyyMMdd_HHmmss"));
                obsDatName = reFileName;
            } else if (2 == satCfg.getFileReNameType()) {
                String stationCode = stationMap.get(srcFile.getName().split("_")[1]);
                reFileName = String.format("XMU_%s_%s.dat",
                        LocalDateTimeUtil.format(fileTime, "yyyy_MM_dd_HH_mm_ss"),
                        StrUtil.isEmpty(stationCode) ? String.format("%02d", 0) : stationCode);
            }
            FileUtil.mkdir(satCfg.getMovePath());
            String renameFilePath = satCfg.getMovePath() + File.separator + reFileName;
            String oldPath = srcFile.getPath();
            File moveFile = new File(renameFilePath);
            // 移动路径下，已存在文件，直接重命名(bak_5位随机数)
            if (moveFile.exists()) {
                moveFile.renameTo(new File(moveFile.getParent() + File.separator + "bak_" + RandomUtil.randomNumbers(5) + "_" + moveFile.getName()));
            }
            srcFile.renameTo(moveFile);
            srcFile = new File(renameFilePath);
            log.info("【{}】移动文件{}==>>>{}", satCfg.getSatEnName(), oldPath, renameFilePath);
            addObsThread(satCfg, srcFile, obsDatName);
        });
    }

    private void addObsThread(SatelliteConfig satCfg, File srcFile, String obsDatName) {
        String obsFilePath = satCfg.getSatEnName() + "/" + obsDatName;
        newSingleThreadPool.execute(new UploadObsThread(satCfg.getSatEnName(), obsFilePath, srcFile, threadPoolFile));
    }

    private void initLinkThreadPool() {
        String sourcePath = getSourcePath();
        threadPoolFile = new File(sourcePath + File.separator + "thread_pool.txt");
        log.info("加载队列文件配置文件", threadPoolFile.getPath());
        if (!threadPoolFile.exists()) {
            FileUtil.writeUtf8String("", threadPoolFile);
            log.info("未找到队列文件，初始化队列文件》》》{}", threadPoolFile.getPath());
        }
        List<String> uploadObsFileList = FileUtil.readLines(threadPoolFile, CharsetUtil.UTF_8);
        uploadObsFileList.forEach(fileInfo -> {
            if (StrUtil.isNotEmpty(fileInfo)) {
                newSingleThreadPool.execute(new UploadObsThread(fileInfo, threadPoolFile));
            }
        });
    }

    private void initSatelliteList() {
        log.info("====初始化卫星扫描配置====");
        String sourcePath = getSourcePath();
        File cfgFile = new File(sourcePath + File.separator + "sys_cfg.txt");
        if (!cfgFile.exists() || cfgFile.length() == 0) {
            log.info("未找到卫星扫描配置，初始化配置文件》》》{},请按照demo配置后，重新启动程序", cfgFile.getPath());
            FileUtil.writeUtf8Lines(Arrays.asList(JSONUtil.toJsonStr(Arrays.asList(new SatelliteConfig("demo", "demo", 0, "demo", 1, "demo", 1L)))), cfgFile);
            return;
        }
        log.info("加载卫星配置文件{}", cfgFile.getPath());
        String sysCfg = FileUtil.readString(cfgFile, CharsetUtil.UTF_8);
        handleSatelliteList = JSONUtil.toList(sysCfg, SatelliteConfig.class);
        handleSatelliteList.forEach(cfg -> {
            cfg.setMinByteLength(cfg.getMinFileLength() * 1024 * 1024);
        });
        log.info(JSONUtil.toJsonStr(stationMap));
    }

    private String getSourcePath() {
        String path = this.getClass().getProtectionDomain().getCodeSource().getLocation().getPath();
        log.info("程序路径》》》{}", path);
        path = path.replaceAll("file:", "");
        int jarIndex = path.indexOf(".jar");
        if (jarIndex > -1) {
            path = path.substring(0, jarIndex);
            log.info("jar路径》》》{}", path);
            path = path.substring(0, path.lastIndexOf("/"));
            log.info("jar目录》》》{}", path);
        }
        return path;
    }

    private void initStationMap() {
        log.info("====初始化地面站配置====");
        String sourcePath = getSourcePath();
        File cfgFile = new File(sourcePath + File.separator + "station_cfg.txt");
        log.info("加载地面站配置文件{}", cfgFile.getPath());
        if (!cfgFile.exists() || cfgFile.length() == 0) {
            log.info("未找到地面站配置文件，初始化配置文件》》》{}", cfgFile.getPath());
            FileUtil.writeUtf8Lines(Collections.singletonList("demo=demo"), cfgFile);
        }
        // 数据库
        stationMap.put("21520067", "ASBJ");
        stationMap.put("21520022", "JH");
        stationMap.put("21520011", "ZW");
        stationMap.put("21520062", "QTH");
        stationMap.put("21520013", "ZW");
        stationMap.put("01100501", "JHZ-3");
        stationMap.put("01100102", "JH-1.8（BX）");
        stationMap.put("20000013", "XMU");
        stationMap.put("21520063", "QTH");
        stationMap.put("20100101", "KEL-1.8（BX）");
        stationMap.put("06100103", "QTH-1.8Z3（BX）");
        stationMap.put("21520031", "FZ");
        stationMap.put("06100104", "QTH-2.5Z4（BX）");
        stationMap.put("0C100101", "SJZ-7.5（KNY）");
        stationMap.put("21520021", "JH");
        stationMap.put("02300301", "KTY-SYZ");
        stationMap.put("21520041", "SY");
        stationMap.put("13300301", "KTY-MYZ");
        stationMap.put("21520051", "HEB");
        stationMap.put("06100101", "QTH-1.8Z1（BX）");
        stationMap.put("06100102", "QTH-1.8Z2（BX）");
        stationMap.put("1A300101", "KTY-KSZ");
        stationMap.put("22100101", "TZ");
        stationMap.put("1D200101", "SDHN-1");
        stationMap.put("1E300101", "CD");
        stationMap.put("21551832", "YXQTHZ3");
        // KTY使用
        stationMap.put("MY", "13300301");
        stationMap.put("KS", "1A300101");
        stationMap.put("SY", "02300301");

        List<String> sysCfg = FileUtil.readLines(cfgFile, CharsetUtil.UTF_8);
        if (CollectionUtil.isNotEmpty(sysCfg)) {
            log.info("读取地面站配置文件");
            sysCfg.forEach(cfgDtl -> {
                if (StrUtil.isNotEmpty(cfgDtl)) {
                    String[] cfgDtlArray = cfgDtl.split("=");
                    if (ArrayUtil.isNotEmpty(cfgDtlArray) && cfgDtlArray.length == 2) {
                        log.info("解析{}", cfgDtl);
                        stationMap.put(cfgDtlArray[0].trim(), cfgDtlArray[1].trim());
                    }
                }
            });
        }

        log.info(JSONUtil.toJsonStr(stationMap));
    }
}
