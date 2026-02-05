package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.utils.*;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class DataTransPackageThread extends Thread {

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

        BPackage bPackage = SpringUtil.getBean(IBPackageService.class).lambdaQuery().eq(BPackage::getSatelliteId, parseDatConfig.getSatelliteId()).eq(BPackage::getPkgDesc, fileType).one();
        if (ObjectUtil.isNull(bPackage)) {
            log.error("异常数据包 {} ", fileName);
            endThread();
            return;
        }
        HWOBSUtil.multipartDownload(parseDatConfig.getBucketName(), parseDatConfig.getObsFilePath(), tempPath);
        log.info("文件已下载至>>>  {}", tempPath);

        readPackage(tempPath, bPackage);
        endThread();
    }

    /**
     * 读取遥测包，并进行数据初始化，并推送至MQ
     *
     * @param filePath
     * @param bPackage
     */
    private void readPackage(String filePath, BPackage bPackage) {
        List<BPackageData> packageDataList = new ArrayList<>();
        int byteLength = bPackage.getPkgLen() + 1;
        Timestamp timestamp = new Timestamp(System.currentTimeMillis());
        byte[] readBytes = new byte[byteLength];
        try {
            BufferedInputStream inputStream = new BufferedInputStream(new FileInputStream(filePath));
            while (inputStream.read(readBytes) != -1) {

                byte[] buffer = new byte[readBytes.length];
                System.arraycopy(readBytes, 0, buffer, 0, readBytes.length);

                Timestamp satelliteTime = null;
                String checkData = null;
                switch (bPackage.getPkgDesc()) {
                    case "GPS原始测量", "BD原始测量" -> {
                        checkData = ByteUtil.toHex(ByteUtil.subByLength(buffer, 26, 2));
                        satelliteTime = SatelliteTimeUtil.calculateGpsTime(ByteUtil.toLong(ByteUtil.subByLength(buffer, 26, 2)), ByteUtil.toLong(ByteUtil.subByLength(buffer, 28, 4))
                                , ByteUtil.toLong(ByteUtil.subByLength(buffer, 32, 4)));
                    }
                    case "GNSS定位广播" -> {
                        checkData = ByteUtil.toHex(ByteUtil.subByLength(buffer, 1, 4));
                        satelliteTime = SatelliteTimeUtil.calcUTCTime(ByteUtil.toInt(ByteUtil.subByLength(buffer, 1, 4)), 0);
                    }
                    case "轨道姿态广播" -> {
                        checkData = ByteUtil.toHex(ByteUtil.subByLength(buffer, 0, 4));
                        satelliteTime = SatelliteTimeUtil.calcUTCTime(ByteUtil.toInt(ByteUtil.subByLength(buffer, 0, 4)), ByteUtil.toInt(ByteUtil.subByLength(buffer, 4, 2)));
                    }
                }
                if (checkData.replaceAll("AA", StrUtil.EMPTY).length() == 0) {
                    continue;
                }
                packageDataList.add(new BPackageData(buffer, satelliteTime, timestamp, bPackage.getId()));
                readBytes = new byte[byteLength];
            }
            inputStream.close();
        } catch (Exception e) {
            log.error("提取失败 {}", filePath);
        }
        if (CollectionUtil.isNotEmpty(packageDataList)) {
            log.info(" {} 解析完成 {} ~ {}", bPackage.getPkgDesc(), packageDataList.get(0).getSatelliteTime(), packageDataList.get(packageDataList.size() - 1).getSatelliteTime());
            IRocketMQService rocketMQService = SpringUtil.getBean(IRocketMQService.class);
            for (BPackageData packageData : packageDataList) {
                /* 将BPackageData置入数据同步队列 */
                rocketMQService.asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_POSTGRESQL_PACKAGE_DATA_SAVE_MSG, packageData);
            }
        }
        FileUtil.del(filePath);
    }

    private void endThread() {
        SpringUtil.getBean(IRedisService.class).hDel(SatRedisGlobalConstant.HASH_SMS_TELEMETRY_DATA_TRANS_PACKAGE, parseDatConfig.getObsFilePath());
        log.info("解析完成，移除【数传遥测包析队列】==>> {}", parseDatConfig.getObsFilePath());
    }

}
