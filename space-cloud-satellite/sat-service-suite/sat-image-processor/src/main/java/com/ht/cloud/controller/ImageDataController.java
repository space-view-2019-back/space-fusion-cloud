package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.handle.ImageProcessor;
import com.ht.cloud.handle.ImageProcessorFactory;
import com.ht.cloud.handle.thread.factory.BlockingQueueThreadPool;
import com.ht.cloud.model.bo.DataTransFileInfo;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBSatelliteService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequestMapping("/imageData")
@RestController
public class ImageDataController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IRedisService redisService;

    @RequestMapping(value = "/handle")
    public CommonResponse<Object> handle(@RequestBody DataTransFileInfo fileInfo) {
        if (ObjectUtil.isEmpty(fileInfo)) {
            log.error("参数未空");
            return CommonResponse.error("参数未空");
        }
        if (StringUtils.isEmpty(fileInfo.getSroucePath())) {
            log.error("getSroucePath 必填");
            return CommonResponse.error("getSroucePath 必填");
        }
        BSatellite sat = satelliteService.getById(fileInfo.getSatelliteId());
        if (null == sat) {
            log.error("getSatelliteId 错误");
            return CommonResponse.error("getSatelliteId 必填");
        }
        ImageProcessor util = ImageProcessorFactory.getImageProcessorUtil(sat, fileInfo);
        if (ObjectUtil.isNotEmpty(util)) {
            String redisKey = util.getRedisKey();
            if (redisService.hasKey(redisKey)) {
                log.info("{} 已添加至队列,请等待处理完成", fileInfo.getSroucePath());
                return CommonResponse.success("正在处理");
            }
            redisService.set(redisKey, true);
            log.info("{}#添加至队列，等待处理", fileInfo.getSroucePath());
            BlockingQueueThreadPool.getBlock1().execute(util);
        }
        return CommonResponse.success("");
    }
}
