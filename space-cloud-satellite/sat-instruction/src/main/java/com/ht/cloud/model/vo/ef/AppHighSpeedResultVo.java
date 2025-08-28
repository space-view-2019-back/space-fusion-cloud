package com.ht.cloud.model.vo.ef;

import com.ht.cloud.model.entity.BHighSpeedHistory;
import com.ht.cloud.model.enums.HighSpeedHandle;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppHighSpeedResultVo {

    private String fileName;

    private String description;

    private HighSpeedHandle handleStatus;


    public AppHighSpeedResultVo(String fileName) {
        this.fileName = fileName;
        this.handleStatus = HighSpeedHandle.HANDLE;
        this.description = handleStatus.getDescription();
    }

    public static AppHighSpeedResultVo emptyResult(String fileName) {
        return new AppHighSpeedResultVo(fileName);
    }

    public static AppHighSpeedResultVo result(BHighSpeedHistory fileHistory) {
        AppHighSpeedResultVo appHighSpeedResultVo = new AppHighSpeedResultVo();
        appHighSpeedResultVo.setFileName(fileHistory.getFileName());
        appHighSpeedResultVo.setHandleStatus(fileHistory.getStatus());
        if (StrUtil.isNotBlank(fileHistory.getHandleDescription())) {
            appHighSpeedResultVo.setDescription(fileHistory.getHandleDescription());
        } else {
            appHighSpeedResultVo.setDescription(fileHistory.getStatus().getDescription());
        }
        return appHighSpeedResultVo;

    }
}