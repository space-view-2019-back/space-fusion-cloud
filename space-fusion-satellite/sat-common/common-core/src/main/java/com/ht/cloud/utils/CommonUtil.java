package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.bo.quality.QualityInfoBo;
import com.ht.cloud.model.dto.TaskDataHandleTypeDTO;
import com.ht.cloud.model.enums.QualityTypeEnum;
import com.ht.cloud.model.enums.TaskDataSubTypeEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-03
 **/

public class CommonUtil {
    /**
     * 在Integer数组中二分查找数组中最接近目标数的数的索引
     */
    public static int binarySearch(List<Double> arr, Double targetNum) {
        int left = 0, right = 0;
        for (right = arr.size() - 1; left != right; ) {
            int midIndex = (right + left) / 2;
            int mid = (right - left);
            double midValue = arr.get(midIndex);
            if (targetNum == midValue) {
                return midIndex;
            }

            if (targetNum > midValue) {
                left = midIndex;
            } else {
                right = midIndex;
            }

            if (mid <= 2) {
                break;
            }
        }

        return (arr.get(right) - arr.get(left)) / 2 > targetNum ? right : left;
    }

    /**
     * 根据子类型获取对应的参数值
     *
     * @param options
     * @param subTypeEnum
     * @return
     */
    public static String getOptionVal(List<TaskDataHandleTypeDTO> options, TaskDataSubTypeEnum subTypeEnum) {
        for (TaskDataHandleTypeDTO option : options) {
            if (CollectionUtil.isNotEmpty(option.getOptions())) {
                String ret = getOptionVal(option.getOptions(), subTypeEnum);
                if (null != ret) {
                    return ret;
                }
            }
            if (subTypeEnum.getSubType().equals(option.getHandleType())) {
                return option.getSelected().get(0).toString();
            }
        }
        return null;
    }

    /**
     * 根据渠道返回处理类型
     *
     * @param options
     * @param channel
     * @return
     */
    public static int getTaskDataHandleType(List<TaskDataHandleTypeDTO> options, String channel) {
        for (TaskDataTypeEnum checkEnum : TaskDataTypeEnum.values()) {
            TaskDataHandleTypeDTO option = getTaskDataHandleType(options, checkEnum.getType());
            if (!TaskDataTypeEnum.IMAGING_TASK_FILE.equals(checkEnum)) {
                if (null != option && channel.equals(option.getChannel())) {
                    return checkEnum.getType();
                }
            } else if (ObjectUtil.isNotNull(option)) {
                for (TaskDataHandleTypeDTO subOption : option.getOptions().get(0).getOptions()) {
                    if (channel.equals(subOption.getValue())) {
                        return option.getHandleType();
                    }
                }
            }
        }
        return 0;
    }

    /**
     * 根据处理类型返回配置信息
     *
     * @param options
     * @param handleType
     * @return
     */
    public static TaskDataHandleTypeDTO getTaskDataHandleType(List<TaskDataHandleTypeDTO> options, Integer handleType) {
        for (TaskDataHandleTypeDTO option : options) {
            if (option.getHandleType().equals(handleType)) {
                return option;
            }
        }
        return null;
    }

    public static <T> Page<T> copyPage(Page<?> srcPage, List<T> dataList) {
        Page<T> retPage = Page.of(srcPage.getCurrent(), srcPage.getSize(), srcPage.getTotal());
        retPage.setRecords(dataList);
        return retPage;
    }

    public static void appendQualityInfo(Long taskId, Timestamp insertTime, QualityTypeEnum qualityType) {
        appendQualityInfo(taskId, QualityInfoBo.getTime(insertTime), qualityType);
    }

    public static void appendQualityInfo(Long taskId, LocalDateTime insertTime, QualityTypeEnum qualityType) {
        appendQualityInfo(taskId, QualityInfoBo.getTime(insertTime), qualityType);
    }

    public static void appendQualityInfo(Long taskId, String time, QualityTypeEnum qualityType) {
        String redisKey = String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_QUALITY_INFO, taskId);
        IRedisService redisService = SpringUtil.getBean(IRedisService.class);
        Object rdsObj = redisService.hGet(redisKey, time);
        QualityInfoBo qualityInfoBo = JacksonUtil.parseObject(rdsObj, QualityInfoBo.class);
        if (ObjectUtil.isNull(rdsObj)) {
            qualityInfoBo = new QualityInfoBo();
        }
        qualityInfoBo.getTypeList().add(qualityType);
        redisService.hSet(redisKey, time, qualityInfoBo.toJson());
        redisService.convertAndSend(SatRedisGlobalConstant.TOPIC_INFORMATION_QUALITY_MESSAGE_SEND, taskId);
    }

    public static String getSatelliteReg(Long satelliteId) {
        return String.format("\"%s\"", satelliteId);
    }


}