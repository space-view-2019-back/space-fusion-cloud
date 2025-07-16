package com.wfms.entity;

import com.wfms.entity.base.BaseEntity;
import com.wfms.util.CacheUtil;
import com.wfms.vo.SelectVO;
import com.wfms.vo.work.WorkTypeVo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-02-27
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BWorkType extends BaseEntity {


    /**
     * 父节点
     */
    private Long parentId;

    /**
     * 名称
     */
    private String name;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 层级
     */
    private Integer level;

    /**
     * 层级路径
     */
    private String path;

    /**
     * 物理删除
     */
    private boolean delete;


    public BWorkType(Long id, Long parenId, String name) {
        setId(id);
        this.parentId = parenId;
        this.name = name;
        if (isAdd()) {
            setCreateInfo();
        } else {
            setUpdateInfo();
        }
    }

    public BWorkType(Long id, Integer level, String path) {
        setId(id);
        this.level = level;
        this.path = path;
    }

    public WorkTypeVo transShow() {
        return new WorkTypeVo(id, parentId, name, CacheUtil.instance.getUserNameMap().get(createUserId), createTime, sort, level);
    }

    public SelectVO transSelect() {
        return new SelectVO(name, id);
    }

}
