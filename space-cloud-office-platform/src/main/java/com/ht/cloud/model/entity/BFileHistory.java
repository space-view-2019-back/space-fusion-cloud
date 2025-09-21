package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.StorageTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_file_history")
public class BFileHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 系统ID
     */
    private Long systemId;

    /**
     * 流程ID
     */
    private Long processId;

    /**
     * 存储类型（0本地 1OBS）
     */
    private StorageTypeEnum type;

    /**
     * 文件名称
     */
    private String name;

    /**
     * 文件大小
     */
    private String size;

    /**
     * 文件路径
     */
    private String path;

    /**
     * 附加路径（OBS为桶名称）
     */
    private String extPath;

    /**
     * 访问地址（OBS为绝对路径）
     */
    private String hostUrl;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 创建人
     */
    private Long createBy;
}
