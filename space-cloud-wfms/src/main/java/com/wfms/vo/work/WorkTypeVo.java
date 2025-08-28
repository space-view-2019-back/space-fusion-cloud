package com.wfms.vo.work;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkTypeVo {

    @ApiModelProperty(value = "ID（传值为修改）")
    private Long id;

    @ApiModelProperty(value = "父节点")
    private Long parentId;

    @ApiModelProperty(value = "名称(2-20)")
    private String name;

    @ApiModelProperty(value = "创建人")
    private String createUser;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime createTime;

    @ApiModelProperty(value = "序号")
    private Integer sort;

    @ApiModelProperty(value = "层级")
    private Integer level;

    @ApiModelProperty(value = "是否显示")
    private Boolean show;

    @ApiModelProperty(value = "序号路径")
    private String path;

    private List<WorkTypeVo> children = new ArrayList<>();

    public WorkTypeVo(Long id, Long parentId, String name, String createUser, LocalDateTime createTime, Integer sort, Integer level) {
        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.createUser = createUser;
        this.createTime = createTime;
        this.sort = sort;
        this.level = level;
    }
}
