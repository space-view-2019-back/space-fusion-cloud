package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.StrUtil;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.data.annotation.Id;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("b_model")
public class BModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号名称
     */
    private String name;

    /**
     * 型号代号
     */
    private String code;

    /**
     * 型号类别(宇航、研发)
     */
    private String type;

    /**
     * 卫星数量
     */
    private Integer satelliteCount;

    /**
     * 使用用户
     */
    private String useAccount;

    /**
     * 启动时间
     */
    private LocalDate runDate;

    /**
     * 计划出厂时间
     */
    private LocalDate outFactoryDate;

    /**
     * 项目经理
     */
    private Long projectUserId;

    /**
     * 航天器重量（KG）
     */
    private Double spaceWeight;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;

    public BModel(Long id, String name, String code, String type, Integer satelliteCount, String useAccount, LocalDate runDate, LocalDate outFactoryDate, Long projectUserId, Double spaceWeight) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.type = type;
        this.satelliteCount = satelliteCount;
        this.useAccount = useAccount;
        this.runDate = runDate;
        this.outFactoryDate = outFactoryDate;
        this.projectUserId = projectUserId;
        this.spaceWeight = spaceWeight;
        this.delFlag = DeleteFlagEnum.NORMAL;
    }

    public String showCode() {
        return code + StrUtil.SPACE +name;
    }
}
