package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import com.ht.cloud.model.dto.ding.CustomCardDataDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-28
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_official_review")
public class BOfficialReview extends DingCardEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 发文ID
     */
    private Long releaseId;

    /**
     * 发文主题
     */
    private String releaseTitle;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;


    /**
     * 文件列表
     */
    @TableField(exist = false)
    private String files;

    public BOfficialReview(Long releaseId, String releaseTitle, String files, Long createdBy) {
        this.id = IdUtil.getSnowflakeNextId();
        this.releaseId = releaseId;
        this.releaseTitle = releaseTitle;
        this.createdBy = createdBy;
        this.files = files;
        this.createdAt = LocalDateTime.now();
    }


    @Override
    public void putCardParams(Map<String, CustomCardDataDTO> customCardDataMaps) {

    }
}
