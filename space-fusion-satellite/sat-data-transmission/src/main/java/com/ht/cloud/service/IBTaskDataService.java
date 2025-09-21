package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTaskData;
import com.ht.cloud.model.enums.TaskDataStatusEnum;

import java.io.File;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2022-03-24
 */
public interface IBTaskDataService extends IService<BTaskData> {

    void updateTaskDataStatus(Long id, Long userId, TaskDataStatusEnum statusEnum);

    void updateTaskDataStatus(Long id, Long userId, TaskDataStatusEnum statusEnum, String desc);

    void removeTaskData(Long id);

    void updateGroupId(Long id, Long groupId);

    void pushChannelDat(BDataTransmissionTask dataTransmissionTask, BSatellite satellite, File... channelDatFiles);
}
