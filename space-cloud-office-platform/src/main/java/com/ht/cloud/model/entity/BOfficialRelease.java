package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.enums.UrgencyTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_official_release")
public class BOfficialRelease extends DingCardEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 公文标题
     */
    private String title;

    /**
     * 文件数
     */
    private Integer fileCount;

    /**
     * 文件列表
     */
    private String files;

    /**
     * 紧急程度 (0 - 平急, 1 - 加急, 2 - 特急)
     */
    private UrgencyTypeEnum urgency;

    /**
     * 主送单位
     */
    private String mainRecipient;

    /**
     * 抄送单位
     */
    private String ccRecipient;

    /**
     * 发文编号
     */
    private String officialNo;

    /**
     * 打印份数
     */
    private Integer printCount;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    public BOfficialRelease(String title, Integer fileCount, String files, UrgencyTypeEnum urgency, String mainRecipient, String ccRecipient, String officialNo, Integer printCount, Long createdBy) {
        this.id = IdUtil.getSnowflakeNextId();
        this.title = title;
        this.files = files;
        this.fileCount = fileCount;
        this.urgency = urgency;
        this.mainRecipient = mainRecipient;
        this.ccRecipient = ccRecipient;
        this.officialNo = officialNo;
        this.printCount = printCount;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
    }


    @Override
    public void putCardParams(Map<String, CustomCardDataDTO> customCardDataMaps) {
        customCardDataMaps.get("fileCount").setValue(fileCount.toString());
        customCardDataMaps.get("urgency").setValue(urgency.getDesc());
        customCardDataMaps.get("urgency").setValueColor(urgency.getColor());
    }

}
