package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 项目附件明细（多文件子表）
 * </p>
 *
 * @author Wh
 * @since 2026-11-10
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_projects_attachment")
public class RProjectsAttachment extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 项目ID
     * <p>必填；所属项目</p>
     */
    private Long projectId;

    /**
     * 项目编号
     * <p>必填；保存时的项目编号快照，用于附件与项目编号关联留痕</p>
     */
    private String projectNumber;

    /**
     * 文件名
     * <p>非必填；最长 255 字</p>
     */
    private String fileName;

    /**
     * 文件访问地址
     * <p>必填；文件上传后返回的访问地址，最长 1000 字</p>
     */
    private String fileUrl;

    /**
     * 文件大小（字节）
     * <p>非必填</p>
     */
    private Long fileSize;

    /**
     * 排序号
     * <p>非必填；按上传顺序升序，默认 0</p>
     */
    private Integer sortOrder;
}
