package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisSourceEnum;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
@Data
@NoArgsConstructor
@TableName("b_ais_history")
public class BAisHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * OBS路径
     */
    private String obsPath;

    /**
     * 数据来源：	1：23所	2：TM数传	3：DFH文件扫描	4：数据补录
     */
    private AisSourceEnum sourceType;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 有效文件
     */
    private Boolean valid;


    /**
     * 最后推送时间
     */
    private LocalDateTime lastPushTime;

    /*========================*/
    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private String sateName;

    @TableField(exist = false)
    private Map<AisPushChannelEnum, List<RAisPushHistory>> aisPushChannelMap;

    public BAisHistory(Long satelliteId, String fileName, String obsPath, AisSourceEnum sourceType) {
        this.satelliteId = satelliteId;
        this.fileName = fileName;
        this.obsPath = obsPath;
        this.sourceType = sourceType;
        this.createTime = LocalDateTime.now();
        this.valid = Boolean.TRUE;
    }

    public static BAisHistory makeHistory(Long satelliteId, String fileName, String obsPath, AisSourceEnum sourceType) {
        return new BAisHistory(satelliteId, fileName, obsPath, sourceType);
    }
    public String showName() {
        String[] fileNames = fileName.split("_");
        return fileNames[3].substring(4) + StrUtil.COLON + fileNames[4].substring(0, 2);
    }

}
