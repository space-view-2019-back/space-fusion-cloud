package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.pkg.ImagePackageConfig;
import com.ht.cloud.model.dto.AlnesImageGenerateDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.service.IBParamImageService;
import com.ht.cloud.service.ITDBPackageDataService;
import com.ht.cloud.telemetry.param.ProtocolParam;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class AlnesImageGenerateThread extends Thread {

    private AlnesImageGenerateDTO imageGenerateDTO;

    private BSatellite satellite;

    private IBParamImageService paramImageService;

    private List<BParamImage> paramImageList;

    private BParamImage handleParamImage;

    private List<ImagePackageConfig> imagePackageConfigs;


    public AlnesImageGenerateThread(AlnesImageGenerateDTO imageGenerateDTO, BSatellite satellite, List<ImagePackageConfig> imagePackageConfigs) {
        super("组网图像生成##" + satellite.getCnName());
        this.imageGenerateDTO = imageGenerateDTO;
        this.satellite = satellite;
        this.imagePackageConfigs = imagePackageConfigs;
        this.paramImageService = SpringUtil.getBean(IBParamImageService.class);
        this.paramImageList = new ArrayList<>();
       }

    @Override
    public void run() {
        imagePackageConfigs.forEach(config -> {
            try{
                handlePackage(config);
            } catch (Exception e) {
                log.error("{} 处理失败！！", config.getPkgFLag(), e);
            }
        });
        if (CollectionUtil.isNotEmpty(paramImageList)) {
            paramImageService.saveBatch(paramImageList);
        }
    }


    public void handlePackage(ImagePackageConfig packageConfig) {
        BPackage imgPackage = packageConfig.getPackageInfo();

        // 关联的包ID
        Long[] pkgIds = new Long[]{imgPackage.getId()};
        /* 先找出对应的包数据 */
        Set<BPackageData> packageDataList = SpringUtil.getBean(ITDBPackageDataService.class)
                .query(pkgIds, TimeTypeEnum.SATELLITE_TIME, new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME,TelemetryTypeEnum.CAN_REALTIME},
                        Boolean.FALSE, imageGenerateDTO.getStartTime(), imageGenerateDTO.getEndTime());

        log.info("{}#{}，查询时间段【{}】~【{}】,数据总量{}",satellite.getCnName(),packageConfig.getPkgFLag(), LocalDateTimeUtil.formatNormal(imageGenerateDTO.getStartTime()), LocalDateTimeUtil.formatNormal(imageGenerateDTO.getEndTime()),packageDataList.size());
        if (CollectionUtil.isEmpty(packageDataList)) {
            log.error("卫星[{}#{}]图像参数数据不足！", satellite.getCnName(),packageConfig.getPkgFLag());
            return;
        }

        /**
         * IMG003 图像包ID
         * IMG004 图像总包数
         * IMG005  图像包计数
         * IMG006  图像包数据
         */
        String imageIdParamCode = packageConfig.getImageId(),
                imageCountParamCode = packageConfig.getImageCount(),
                imageCountTotalParamCode = packageConfig.getImageCountTotal(),
                imageDataParamCode = packageConfig.getImageData();

        BParam imageParam = CacheManager.getBParam(satellite.getId(), imageDataParamCode);
        if (ObjectUtil.isNull(imageParam)) {
            log.error("卫星[{}]图像参数[{}]未配置！", satellite.getId(), imageDataParamCode);
            return;
        }
        String defImgDataHex = StrUtil.padAfter(StrUtil.EMPTY, imageParam.getParaLen() * 2, "FF");

        // 先判断是否为残缺的包
        BPackageData firstPkgData = CollectionUtil.getFirst(packageDataList);
        // 包计数及ID提取
        BParamData firstImageCountData = getFixedData(imageCountParamCode, firstPkgData.getData());
        // 存在残缺数据，找到上一圈未结束的图像信息
        if (firstImageCountData.getParamValue() > 0 && !imageGenerateDTO.isFixData()) {
            LocalDateTime imageTime = DateUtil.toLocalDateTime(firstPkgData.getSatelliteTime());
            AlnesImageGenerateDTO fixTelemetryPlan = new AlnesImageGenerateDTO(imageGenerateDTO.getSatelliteId()
                    , imageTime.minusHours(1), imageTime.plusHours(1));
            // 数据拼接
            VirtualThreadExecutorSingleton.getInstance().execute(new AlnesImageGenerateThread(fixTelemetryPlan, satellite, List.of(packageConfig)));
        }
        /*  剔除掉错误的数据 */
        StringBuilder imageBuffer = new StringBuilder(), errorDesc = new StringBuilder();
        resetImageInfo();
        resetErrorDesc(errorDesc);
        // 开始循环包
        AtomicInteger checkIdx = new AtomicInteger();
        AtomicBoolean complete = new AtomicBoolean(true);
        packageDataList.forEach(bPackageData -> {
            try {
                BParamData imageCountData = getFixedData(imageCountParamCode, bPackageData.getData());
                BParamData imageData = getFixedData(imageDataParamCode, bPackageData.getData());

                String imageDataHex = imageData.getRawValue();
                // 处理正常的图像数据,图像计数必须从0开始
                if (imageCountData.getParamValue().intValue() == 0) {
                    log.info("发现图像计数0，新起图片");
                    // 这种情况是新起了图片
                    BParamData imageIdData = getFixedData(imageIdParamCode, bPackageData.getData());
                    BParamData imageCountTotalData = getFixedData(imageCountTotalParamCode, bPackageData.getData());
                    int startIdx = imageDataHex.indexOf("7600320000FFD8");
                    if (ObjectUtil.isNull(imageIdData) || ObjectUtil.isNull(imageCountTotalData) || startIdx < 0) {
                        // 起始包数据不完整，跳过该包，保持当前图片状态不被破坏
                        complete.set(false);
                        log.error("卫星[{}] 新图片起始包[{}]数据不完整，跳过", satellite.getId(), bPackageData.getId());
                        return;
                    }
                    // 上一张图片未结束就新起图片，先将残缺图片信息缓存，避免丢失
                    if (checkIdx.get() > 0) {
                        handleParamImage.setErrorDesc(errorDesc.toString());
                        paramImageList.add(handleParamImage);
                    }
                    resetImageInfo();
                    imageBuffer.setLength(0);
                    imageBuffer.append(imageDataHex.substring(startIdx + 10));
                    // 提取图片统计
                    handleParamImage.setImageInfo(packageConfig.getPackageInfo().showCode(), imageIdData.getParamValue().intValue()
                            , imageCountTotalData.getParamValue().intValue()
                            , satellite.getId(), DateUtil.toLocalDateTime(bPackageData.getSatelliteTime())
                    );
                    checkIdx.set(0);
                } else {
                    // 由于图片不大，所以直接存到内存里面去
                    int imgIdx = imageCountData.getParamValue().intValue(), betweenImgIdx = imgIdx - checkIdx.get();
                    if (betweenImgIdx != 1) {
                        complete.set(false);
                        String errorMsg = String.format("| %s | %s | %s |", checkIdx.get(), imgIdx, betweenImgIdx);
                        log.info(errorMsg);
                        errorDesc.append(errorMsg).append(StrUtil.LF);
                        // 计数跳变大于0时补FF占位；为0或负数（重复/乱序）不追加
                        if (betweenImgIdx > 0) {
                            imageBuffer.append(defImgDataHex.repeat(betweenImgIdx));
                        }
                    }
                    checkIdx.set(imgIdx);
                    if (ObjectUtil.isNotNull(handleParamImage.getImagePkgTotal())
                            && imageCountData.getParamValue().intValue() == handleParamImage.getImagePkgTotal()) {
                        handleParamImage.setEndTime(DateUtil.toLocalDateTime(bPackageData.getSatelliteTime()));
                        int endIdx = imageDataHex.indexOf("FFD976003200");
                        if (endIdx < 0) {
                            // 缺少结束标记，保留全部数据并标记图片不完整
                            complete.set(false);
                            errorDesc.append("| ** | 结束标记缺失 | ** |").append(StrUtil.LF);
                            imageBuffer.append(imageDataHex);
                        } else {
                            // 最后一行图像数据
                            imageBuffer.append(imageDataHex, 0, endIdx + 4);
                        }
                        handleParamImage.setComplete(complete.get());
                        handleParamImage.setErrorDesc(errorDesc.toString());
                        imageGenerateAndUploadToObs(imageBuffer);
                        checkIdx.set(0);
                        complete.set(true);
                        resetErrorDesc(errorDesc);
                    } else {
                        imageBuffer.append(imageDataHex);
                    }
                }
            } catch (Exception e) {
                // 单个包处理异常，不影响整批图片生成
                complete.set(false);
                log.error("卫星[{}] 处理图像包[{}]异常", satellite.getId(), bPackageData.getId(), e);
            }
        });
        // 残缺图像信息缓存
        if (checkIdx.get() > 0) {
            handleParamImage.setErrorDesc(errorDesc.toString());
            paramImageList.add(handleParamImage);
        }

    }

    public BParamData getFixedData(String paramCode, byte[] data) {
        BParam param = CacheManager.getBParam(satellite.getId(), paramCode);
        if (ObjectUtil.isNull(param)) {
            log.error("卫星[{}]参数[{}]未配置！", satellite.getId(), paramCode);
            return null;
        }
        ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(param.getId());
        try {
            return protocolParam.unpack(null, DelayFlagEnum.REALTIME, data, null, null, Boolean.FALSE);
        } catch (Exception e) {
            log.error("卫星[{}]参数[{}]提取异常！", param.getSatelliteId(), param.getParaCode(), e);
            return null;
        }
    }

    public void imageGenerateAndUploadToObs(StringBuilder imageBuffer) {
        File imageFile = null;
        try {
            String imageName = String.format("%s_%s_%s.jpg",satellite.getEnName(), LocalDateTimeUtil.format(handleParamImage.getImageTime(), DatePattern.PURE_DATETIME_PATTERN), RandomUtil.randomString(5));
            imageFile = new File(CacheManager.getTempPath() + imageName);
            byte[] buffer = HexUtil.hexToBytes(imageBuffer.toString());
            try (BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(new FileOutputStream(imageFile))) {
                bufferedOutputStream.write(buffer, 0, buffer.length);
            }
            log.info("生成图像 {}", imageName);
            String pushUrl = HWOBSUtil.multipartUploadByFileName("qx-common-assets", "space-fusion-satellite/sat-image-data/" + satellite.getEnName(), imageFile);
            handleParamImage.setImageUrl(pushUrl);
            paramImageList.add(handleParamImage);
            resetImageInfo(imageBuffer);
        } catch (Exception e) {
            log.error("图像生成并上传OBS失败, 图像时间[{}]", handleParamImage.getImageTime(), e);
        } finally {
            if (ObjectUtil.isNotNull(imageFile) && imageFile.exists() && !imageFile.delete()) {
                log.warn("临时图像文件删除失败: {}", imageFile.getAbsolutePath());
            }
        }
    }

    public void resetErrorDesc(StringBuilder builder) {
        builder.setLength(0);
        builder.append("| 图像计数 | 上一图像计数 | 计数差值 |").append(StrUtil.LF);
        builder.append("| ---- | ---- | ---- |").append(StrUtil.LF);
    }

    public void resetImageInfo(StringBuilder imageBuffer) {
        imageBuffer.setLength(0);
        resetImageInfo();
    }

    public void resetImageInfo() {
        this.handleParamImage = new BParamImage();
    }
}
