package com.ht.cloud.handle;

import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.bo.DataTransFileInfo;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.util.ServiceUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

import java.io.File;

@AllArgsConstructor
@Data
@Slf4j
@EqualsAndHashCode(callSuper = true)
public abstract class ImageProcessor extends Thread {

    protected BSatellite satellite;

    protected DataTransFileInfo fileInfo;

    public abstract void startParse();

    public void run() {
        log.info("{} 开始处理： {}", satellite.getCnName(), fileInfo.getSroucePath());
        try {
            this.startParse();
            log.info("{} 完成处理： {}", satellite.getCnName(), fileInfo.getSroucePath());
            ServiceUtil.instance.taskDataService.updateTaskDataStatus(fileInfo.getDataId(), fileInfo.getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS, "解析完成，源文件删除");
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            ServiceUtil.instance.taskDataService.updateTaskDataStatus(fileInfo.getDataId(), fileInfo.getInsertUserId(), TaskDataStatusEnum.HANDLE_FAIL, e.getMessage());
        } finally {
            new File(fileInfo.getSroucePath()).delete();
            log.info("源文件删除>> {} ", fileInfo.getSroucePath());
            ServiceUtil.instance.taskDataService.removeTaskData(fileInfo.getDataId());
            ServiceUtil.getRedisService().del(getRedisKey());
        }
    }

    public String getRedisKey() {
        return String.format(RedisGlobalConstant.STRING_SMC_IMAGE_PROCESSOR_FILE, satellite.getId(), fileInfo.getSroucePath());
    }
}
