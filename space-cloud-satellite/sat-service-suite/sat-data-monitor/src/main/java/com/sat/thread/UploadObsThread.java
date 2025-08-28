package com.sat.thread;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.CharsetUtil;
import com.sat.utils.HWOBSUtil;
import com.sat.utils.HWOBSUtil.OBSResult;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Arrays;
import java.util.List;

@Slf4j
@NoArgsConstructor
public class UploadObsThread extends Thread {

    private String satName;

    private String obsFilePath;

    private File srcFile;

    private File threadPoolFile;

    private String logInfo;

    @Override
    public void run() {
        log.info("{} 开始上传 从{} 到 {} ", satName, srcFile.getPath(), obsFilePath);
        OBSResult obsResult = HWOBSUtil.multipartUpload("data-transmission-raw-data", obsFilePath, srcFile);
        // 可能会出现断网上传失败，等待2分钟，再次上传,直到成功
        while (!obsResult.getStatus()) {
            int time = 2;
            log.info("{} OBS上传文件{}失败，{}分钟后继续上传", satName, obsFilePath, time);
            ThreadUtil.safeSleep(1000 * 60 * time);
            obsResult = HWOBSUtil.multipartUpload("data-transmission-raw-data", obsFilePath, srcFile);
        }
        log.info("{} OBS上传文件{}完成", satName, obsFilePath);
        // 传输成功,移除队列
        moveLog();
    }

    private void moveLog() {
        List<String> uploadObsFileList = FileUtil.readLines(threadPoolFile, CharsetUtil.UTF_8);
        uploadObsFileList.remove(logInfo);
        // 覆盖写入
        FileUtil.writeUtf8Lines(uploadObsFileList, threadPoolFile);
    }

    public UploadObsThread(String logInfo, File threadPoolFile) {
        this.logInfo = logInfo;
        String[] uploadInfo = logInfo.split("@@");
        this.satName = uploadInfo[0];
        this.obsFilePath = uploadInfo[1];
        this.srcFile = new File(uploadInfo[2]);
        this.threadPoolFile = threadPoolFile;
        log.info("文件【日志】加入队列==》》{}", logInfo);
    }

    public UploadObsThread(String satName, String obsFilePath, File srcFile, File threadPoolFile) {
        super();
        this.satName = satName;
        this.obsFilePath = obsFilePath;
        this.srcFile = srcFile;
        this.threadPoolFile = threadPoolFile;
        this.logInfo = this.satName + "@@" + obsFilePath + "@@" + srcFile.getPath();
        log.info("文件【扫描】加入队列==》》{}", logInfo);
        FileUtil.appendUtf8Lines(Arrays.asList((this.logInfo)), threadPoolFile);
    }
}
