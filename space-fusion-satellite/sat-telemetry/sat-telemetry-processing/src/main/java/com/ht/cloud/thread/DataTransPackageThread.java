package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.model.bo.pkg.CustomPackageTime;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.utils.*;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.*;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class DataTransPackageThread extends Thread {

    /**
     * 每积攒该条数即批量推送一次MQ
     */
    private static final int BATCH_SEND_SIZE = 10;

    private ParseDatConfig parseDatConfig;

    public DataTransPackageThread(ParseDatConfig parseDatConfig) {
        this.parseDatConfig = parseDatConfig; // 使用并发队列
        initThread();
    }

    private void initThread() {
        /* 初始化如队列 */
        String json = JacksonUtil.toJsonString(parseDatConfig);
        SpringUtil.getBean(IRedisService.class).hSet(SatRedisGlobalConstant.HASH_SMS_TELEMETRY_DATA_TRANS_PACKAGE, parseDatConfig.getObsFilePath(), json);
        log.info("加入【数传遥测包析队列】==>> {}", json);


    }

    @Override
    public void run() {
        /* 找到对应的遥测包，并进行匹配 */
        String fileName = FileUtil.getName(parseDatConfig.getObsFilePath()), tempPath = CacheManager.getTempPath() + fileName;
        String[] fileInfos = fileName.split("_");
        String fileType = FileUtil.getPrefix(fileInfos[fileInfos.length - 1]);

        BPackage bPackage = SpringUtil.getBean(IBPackageService.class).lambdaQuery()
                .eq(BPackage::getSatelliteId, parseDatConfig.getSatelliteId())
                .eq(BPackage::getPkgDesc, "_"+fileType).one();
        if (ObjectUtil.isNull(bPackage)) {
            log.error("异常数据包 {} ", fileName);
            endThread();
            return;
        }
        CustomPackageTime customPackageTime = SpringUtil.getBean(IBPackageService.class).getCustomPkgConfig(bPackage.getSatelliteId(), bPackage.getPkgDesc());
        if (ObjectUtil.isNull(customPackageTime)) {
            log.error("该包未配置星时解析 {} ", fileName);
            endThread();
            return;
        }
        HWOBSUtil.multipartDownload(parseDatConfig.getBucketName(), parseDatConfig.getObsFilePath(), tempPath);
        log.info("文件已下载至>>>  {}", tempPath);
        readPackage(customPackageTime,tempPath, bPackage);
        endThread();
    }

    /**
     * 读取遥测包，并进行数据初始化，并推送至MQ
     *
     * @param filePath
     * @param bPackage
     */
    private void readPackage(CustomPackageTime customPackageTime ,String filePath, BPackage bPackage) {
        List<BPackageData> packageDataList = new ArrayList<>(BATCH_SEND_SIZE);
        int byteLength = bPackage.getPkgLen() + 1;
        Timestamp timestamp = new Timestamp(System.currentTimeMillis());
        byte[] readBytes = new byte[byteLength];
        Timestamp startTime = null, endTime = null;
        try {
            BufferedInputStream inputStream = new BufferedInputStream(new FileInputStream(filePath));
            while (inputStream.read(readBytes) != -1) {
                byte[] buffer = new byte[readBytes.length];
                System.arraycopy(readBytes, 0, buffer, 0, readBytes.length);
                ByteUtil.toHex(buffer);
                Timestamp satelliteTime = SatelliteTimeUtil.calcUTCTime(
                        timeInfo(buffer, customPackageTime.getSecOffset(), customPackageTime.getSecLength()),
                        (int) (timeInfo(buffer, customPackageTime.getMsOffset(), customPackageTime.getMsLength()) * customPackageTime.getMsRatio())
                );
                if (ObjectUtil.isNull(startTime)) {
                    startTime = satelliteTime;
                }
                endTime = satelliteTime;
                packageDataList.add(new BPackageData(buffer, satelliteTime, timestamp, bPackage.getId()));
                readBytes = new byte[byteLength];
                /* 每积攒 BATCH_SEND_SIZE 条立即推送至MQ并清空，避免全量数据堆积在内存 */
                if (packageDataList.size() >= BATCH_SEND_SIZE) {
                    sendPackageData(packageDataList, bPackage);
                }
            }
            inputStream.close();
        } catch (Exception e) {
            log.error("提取失败 {}", filePath);
        }
        /* 推送剩余不足一批的数据 */
        sendPackageData(packageDataList, bPackage);
        if (ObjectUtil.isNotNull(startTime)) {
            log.info(" {} 解析完成 {} ~ {}", bPackage.getPkgDesc(), startTime, endTime);
        }
        FileUtil.del(filePath);
    }

    /**
     * 批量推送包数据至MQ，推送完成后清空集合
     * <p>
     * 先拷贝副本再发送，避免发送过程中原集合被清空导致数据丢失；
     * MQ异常仅记录日志，不中断文件解析流程
     *
     * @param packageDataList 待推送的包数据集合，推送完成后会被清空
     * @param bPackage        遥测包
     */
    private void sendPackageData(List<BPackageData> packageDataList, BPackage bPackage) {
        if (CollectionUtil.isEmpty(packageDataList)) {
            return;
        }
        List<BPackageData> sendList = new ArrayList<>(packageDataList);
        try {
            SpringUtil.getBean(IRocketMQService.class).syncBatchSendOrderly(
                    SatRocketMQGlobalConstant.TOPIC_TDENGINE_PACKAGE_DATA_SAVE_MSG, sendList
            );
            log.debug(" {} 批量推送包数据至MQ，本次 {} 条", bPackage.getPkgDesc(), sendList.size());
        } catch (Exception e) {
            log.error(" {} 批量推送包数据至MQ失败，本批 {} 条数据丢弃", bPackage.getPkgDesc(), sendList.size(), e);
        } finally {
            packageDataList.clear();
        }
    }

    public int timeInfo(byte[] buffer,Integer offset, Integer length){
        if(offset < 0){
           return 0;
        }
        return ByteUtil.toInt(ByteUtil.subByLength(buffer, offset, length));
    }

    private void endThread() {
        SpringUtil.getBean(IRedisService.class).hDel(SatRedisGlobalConstant.HASH_SMS_TELEMETRY_DATA_TRANS_PACKAGE, parseDatConfig.getObsFilePath());
        log.info("解析完成，移除【数传遥测包析队列】==>> {}", parseDatConfig.getObsFilePath());
    }

}
