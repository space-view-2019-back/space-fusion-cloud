package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FileTypeEnum {

    KEY_PUSH("key_push", "密钥上传", 1),
    ACCURATE_TLE_DOWNLOAD("accurate_tle_download", "精密定轨数据文件下载", 3),
    DATA_TRANS_DOWNLOAD("data_trans_download", "数传文件下载", 3),
    AIS_PUSH("ais_push", "AIS推送", 0),
    DAT_CACHE_PUSH("dat_cache_push", "dat缓存推送", 0),
    DAT_JOB_PUSH("dat_job_push", "dat定时推送", 0),
    CAN_JOB_PUSH("can_job_push", "can数据定时推送", 0),
    LEO_DOWNLOAD("leo_download", "掩星事件文件下载", 3),
    INS_UPLOAD_8511("ins_upload_8511", "8511高数上注推送（896）", 3),
    INS_UPLOAD_HY("ins_upload_hy", "HY高数上注推送（1024）", 3),
    ;

    private final String type;
    private final String desc;
    private final Integer handleStatus;

    public static FileTypeEnum getEnum(String type) {
        for (FileTypeEnum ety : FileTypeEnum.values()) {
            if (ety.getType().equals(type)) {
                return ety;
            }
        }
        return null;
    }
}
