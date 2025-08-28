package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.RandomUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.service.IBParamImageService;
import com.ht.cloud.service.ITDBPackageDataService;
import com.ht.cloud.telemetry.param.ProtocolParam;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.*;

@Slf4j
public class AlnesImageGenerateThread extends Thread {

    private BTelemetryPlan telemetryPlan;

    private BSatellite satellite;

    private BPackage imgPackage;

    private IBParamImageService paramImageService;

    private List<BParamImage> paramImageList;

    private BParamImage handleParamImage;

    public AlnesImageGenerateThread(BTelemetryPlan telemetryPlan, BSatellite satellite, BPackage imgPackage) {
        super("组网图像生成##" + satellite.getCnName());
        this.telemetryPlan = telemetryPlan;
        this.telemetryPlan.setActualStartTime(telemetryPlan.getActualStartTime().minusMinutes(5));
        this.telemetryPlan.setActualEndTime(telemetryPlan.getActualEndTime().plusMinutes(5));
        this.satellite = satellite;
        this.imgPackage = imgPackage;
        this.paramImageService = SpringUtil.getBean(IBParamImageService.class);
        this.paramImageList = new ArrayList<>();
        log.info("{}#，查询时间段【{}】~【{}】", getName(), LocalDateTimeUtil.formatNormal(telemetryPlan.getActualStartTime()), LocalDateTimeUtil.formatNormal(telemetryPlan.getActualEndTime()));
    }

    @Override
    public void run() {
        // 关联的包ID
        Long[] pkgIds = new Long[]{imgPackage.getId()};
        /* 先找出对应的包数据 */
        Set<BPackageData> packageDataList = SpringUtil.getBean(ITDBPackageDataService.class)
                .query(pkgIds, TimeTypeEnum.SATELLITE_TIME, new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                        Boolean.FALSE, telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
        /**
         * IMG003 图像包ID
         * IMG004 图像总包数
         * IMG005  图像包计数
         * IMG006  图像包数据
         */
        String imageIdParamCode = "IMG003", imageCountParamCode = "IMG005", imageCountTotalParamCode = "IMG004", imageDataParamCode = "IMG006";

        if (CollectionUtil.isNotEmpty(packageDataList)) {
            /*  剔除掉错误的数据 */
            packageDataList.removeIf(item -> !item.getValid());

            Map<Integer, Map<String, ImageData>> imageIdMap = new HashMap<>();

            // 开始循环包
            packageDataList.forEach(bPackageData -> {
                BParamData imageCountData = getFixedData(imageCountParamCode, bPackageData.getData()),
                        imageIdData = getFixedData(imageIdParamCode, bPackageData.getData()),
                        imageCountTotalData = getFixedData(imageCountTotalParamCode, bPackageData.getData());
                ImageData imageData = new ImageData(imageIdData.getParamValue().intValue()
                        , imageCountData.getParamValue().intValue()
                        , imageCountTotalData.getParamValue().intValue());
                // ImageData imageData = new ImageData(1,imageCountData.getParamValue().intValue());

                Map<String, ImageData> imageDataMap = imageIdMap.getOrDefault(imageData.getImageId(), new HashMap<>());
                imageIdMap.putIfAbsent(imageData.getImageId(), imageDataMap);
                imageDataMap.putIfAbsent(imageData.getImageKey(), imageData);
                log.info("== {}== {}", imageData.msg(), bPackageData.getSatelliteTime());

                String imageDataHex = getFixedData(imageDataParamCode, bPackageData.getData()).getRawValue();
                // //处理正常的图像数据,图像计数必须从0开始
                if (imageCountData.getParamValue().intValue() == 0) {
                    log.info("发现图像计数0，新起图片");
                    imageData.setImageData(imageDataHex.substring(imageDataHex.indexOf("7600320000FFD8") + 10));
                } else {
                    if (imageCountData.getParamValue().equals(imageCountTotalData.getParamValue())) {
                        imageData.setImageData(imageDataHex.substring(0, imageDataHex.indexOf("FFD976003200") + 4));
                    } else {
                        imageData.setImageData(imageDataHex);
                    }
                }
            });

            imageIdMap.forEach((imageId, msgDataMap) -> {
                StringBuilder imageBuffer = new StringBuilder();
                msgDataMap.values().stream().sorted(Comparator.comparing(ImageData::getPackageId)).forEach(imageData -> {
                    imageBuffer.append(imageData.getImageData());
                });
                imageGenerate(imageBuffer, imageId);

            });
        }

    }

    public BParamData getFixedData(String paramCode, byte[] data) {
        BParam param = CacheManager.getBParam(satellite.getId(), paramCode);
        ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(param.getId());
        try {
            return protocolParam.unpack(null, DelayFlagEnum.REALTIME, data, null, null, Boolean.FALSE);
        } catch (Exception e) {
            log.error("卫星[{}]参数[{}]提取异常！", param.getSatelliteId(), param.getParaCode());
            e.printStackTrace();
            return null;
        }
    }

    public void imageGenerate(StringBuilder imageBuffer, Integer imageId) {
        try {
            String imageName = String.format("%s_%s_%s.jpg", satellite.getCnName(), imageId, RandomUtil.randomString(5));
            File imageFile = new File(CacheManager.getTempPath() + imageName);
            FileOutputStream fileOutputStream = new FileOutputStream(imageFile);
            BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(fileOutputStream);
            // 读取源文件的字节并写入目标文件
            byte[] buffer = HexUtil.hexToBytes(imageBuffer.toString());
            bufferedOutputStream.write(buffer, 0, buffer.length);
            bufferedOutputStream.close();
            log.info("生成图像 {}", imageName);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void resetImageInfo(StringBuilder imageBuffer) {
        imageBuffer.setLength(0);
        setHandleParamImage(new BParamImage());
    }

    public BParamImage getHandleParamImage() {
        return handleParamImage;
    }

    public void setHandleParamImage(BParamImage handleParamImage) {
        this.handleParamImage = handleParamImage;
    }
}
