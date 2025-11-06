package com.sf.biz.model.dto.project;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BProjects;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 项目分页查询DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPageQueryDTO extends Page<BProjects> {


    /**
     * 项目名称/项目编号/项目简称（模糊查询）
     */
    private String projectQuery;


}
