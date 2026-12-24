package com.sf.biz.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.project.ProjectBatchSaveRowDTO;
import com.sf.biz.model.dto.project.ProjectCloseDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectDeleteRequestDTO;
import com.sf.biz.model.dto.project.ProjectDetailRequestDTO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.dto.project.ProjectProgressLatestBatchDTO;
import com.sf.biz.model.dto.project.ProjectProgressReportDTO;
import com.sf.biz.model.dto.project.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.biz.model.vo.project.ProjectImportRowVO;
import com.sf.biz.model.vo.project.ProjectProgressLatestVO;
import com.sf.biz.model.vo.project.ProjectProgressVO;
import com.sf.biz.service.IBProjectsProgressService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IDCustomDictService;
import com.sf.biz.service.IProjectImportService;
import com.sf.biz.service.IProjectProgressTimelineService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * 项目相关接口
 *
 * @author Wh
 * @since 2025-09-22
 */
@Tag(name = "projectController", description = "项目相关接口，包括项目创建、更新、分页查询、详情、删除及下拉列表")
@Slf4j
@RestController
@RequestMapping("/project")
@SatPermission(apiDesc = "项目相关接口")
@RequiredArgsConstructor
public class ProjectController {

    private final IBProjectsService projectsService;

    private final IDCustomDictService customDictService;

    private final IProjectImportService projectImportService;

    private final IBProjectsProgressService projectsProgressService;

    private final IProjectProgressTimelineService progressTimelineService;


    private final List<String> PLAN_ACCESS_SUFFIX = StrUtil.split("jpg|jpeg|png|gif|bmp|pdf|txt|doc|docx|xls|xlsx|ppt|pptx|csv", "|");

    private final List<String> ACCESS_IMPORT_SUFFIX = StrUtil.split("xls|xlsx", "|");


    /**
     * 文件远程上传
     *
     * @param file
     * @return
     */
    /*@Operation(summary = "远程文件上传", description = "将文件上传至远程文件存储，返回文件的访问地址")
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传")
    public CommonResponse<String> addFile(
            @RequestParam Long planId,
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!PLAN_ACCESS_SUFFIX.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展: " + prefix);
        }
        long currId = StpUtil.getLoginIdAsLong();
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(customDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        File tempFile = new File(remoteFileCfg.getStoragePath() + IdUtil.getSnowflake().nextIdStr() + "_" + file.getOriginalFilename());
        *//* 文件写入  *//*
        if (ObjectUtil.isNotNull(file)) {
            try {
                file.transferTo(tempFile);
                log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());
            } catch (IOException e) {
                log.error("报告上传失败！", e);
            }
        }
        return CommonResponse.success(remoteFileCfg.getHostPath() + tempFile.getName());
    }*/

    /**
     * 创建项目
     * <p>按项目代号判定同一性：传入代号命中已有项目时，判定为同一个项目，复用该记录并转为在研
     * （项目状态类型置为签约转化、项目状态置为推进中），公共字段以原记录为准，仅写入在研扩展字段，
     * 原记录数据全部保留；未命中则以该代号新建；不传代号时按项目类型的编号规则自动生成代号。</p>
     *
     * @param createDTO 项目创建信息
     * @return 项目ID
     */
    @Operation(summary = "创建项目",
            description = "根据项目创建信息新增项目；传入项目代号时：命中已有项目则复用该记录并转为在研（项目状态置为推进中，补写合同/成本字段，原记录数据保留），未命中则以该代号新建；不传代号则按编号规则自动生成")
    @PostMapping("/create")
    @SatPermission(apiDesc = "创建项目")
    public CommonResponse<Long> createProject(@RequestBody @Valid ProjectCreateDTO createDTO) {
        log.info("开始创建项目，项目名称: {}, 项目类型: {}", createDTO.getProjectName(), createDTO.getProjectCategory());
        return CommonResponse.success(projectsService.createProject(createDTO, SpaceFusionStpUtil.getLoginInfo()));
    }

    /**
     * 项目导入解析（不落库）
     * <p>一次导入只对应一种项目状态类型：由 {@code type} 参数指定（1-市场开拓，2-在研）；
     * 新版模板不再包含状态类型列，{@code type} 未传且行内无类型时报错。</p>
     * <p>模板分类列：项目类型（型号/单机产品销售/协外/预先研究/自主研发）、项目分类（整星/平台、
     * 单机产品/软件、地面设备/服务）。</p>
     * <p>「在研」需补齐在研扩展字段（合同总额、是否签署合同、交付时间、三个支出上限额、目标利润），
     * 「市场开拓」忽略这些字段；实际发生额与回款额（已收款、到期未收款、三个实际支出）一律非必填。</p>
     *
     * @param file 项目导入模板
     * @param type 导入类型：1-市场开拓，2-在研（也接受「在研」「市场开拓」「立项」「签约转化」）
     * @return 逐行解析数据，字段为驼峰，前端用于填充项目草稿
     */
    @Operation(summary = "项目导入解析", description = "解析项目导入模板，按行返回驼峰字段数据（字段集与项目创建DTO一致：项目代号、名称、项目类型、项目分类、用户、负责人、责任部门、诉求及在研扩展字段）；type 指定本次导入的项目状态类型（1-市场开拓，2-在研），新版模板不含该列，type 必传；前端用于填充项目草稿；不落库")
    @PostMapping("/import")
    @SatPermission(apiDesc = "项目导入")
    public CommonResponse<List<ProjectImportRowVO>> importProjects(
            @Parameter(description = "项目导入模板", required = true) @RequestParam("file") MultipartFile file,
            @Parameter(description = "导入类型（项目状态类型），必传：1-市场开拓，2-在研（也接受「在研」「市场开拓」「立项」「签约转化」）；新版模板不含类型列，未传将报错")
            @RequestParam(value = "type", required = false) String type) {
        log.info("开始解析项目导入文件：{}，导入类型：{}", file.getOriginalFilename(), type);
        return CommonResponse.success(projectImportService.parse(file, parseProjectType(type)));
    }

    /**
     * 解析项目类型
     * <p>识别规则：标识 / 标准名 / 别名。</p>
     *
     * @param type 类型文本
     * @return 项目状态类型，未传返回 null（由行内类型逐行处理）；无法识别则报错
     */
    private ProjectTypeEnum parseProjectType(String type) {
        if (StrUtil.isBlank(type)) {
            return null;
        }
        ProjectTypeEnum projectType = ProjectTypeEnum.fromLabel(type);
        if (Objects.isNull(projectType)) {
            throw new InvalidParamException("项目状态类型不正确：" + type);
        }
        return projectType;
    }

    /**
     * 项目批量保存
     * <p>前端把「项目导入解析」返回的行数据原样回传，一次性批量落库。</p>
     * <p>一次保存只对应一种项目状态类型：传 {@code type} 时整批按该类型落库（覆盖行内状态类型），
     * 不传时按行内状态类型逐行处理。</p>
     * <p>校验规则：除「用户初步诉求」外全部必填（含项目代号）；项目状态类型为「在研」（签约转化，2）时
     * 在研扩展字段（合同总额、是否签署合同、交付时间、三个支出上限额、目标利润）必填，
     * 「市场开拓」（1）时忽略这些字段；已收款、到期未收款与三个实际支出额一律非必填；
     * 项目负责人与责任部门只接受 ID（中文名会被忽略）。
     * 任一行不通过则整批不保存，并汇总全部错误行号与原因返回。</p>
     *
     * @param rows 导入解析行数组
     * @param type 保存类型：1-市场开拓，2-在研（也接受「在研」「市场开拓」「立项」「签约转化」）
     * @return 落库后的项目ID列表（与入参行序一致）
     */
    @Operation(summary = "项目批量保存", description = "批量保存导入解析出的项目行；一次保存只对应一种项目状态类型，type 指定该类型（1-市场开拓，2-在研），不传则按行内状态类型逐行处理；除用户初步诉求外全部必填（含项目代号），在研扩展字段在状态类型为2（在研）时必填、市场开拓时忽略，负责人与责任部门只接受ID；任一行校验不通过则整批不保存并返回全部错误")
    @PostMapping("/batchSave")
    @SatPermission(apiDesc = "项目批量保存")
    public CommonResponse<List<Long>> batchSave(
            @RequestBody List<ProjectBatchSaveRowDTO> rows,
            @Parameter(description = "保存类型（项目状态类型）：1-市场开拓，2-在研（也接受「在研」「市场开拓」「立项」「签约转化」）；不传则按行内状态类型")
            @RequestParam(value = "type", required = false) String type) {
        log.info("开始批量保存项目，共{}行，保存类型：{}", rows == null ? 0 : rows.size(), type);
        return CommonResponse.success(projectImportService.batchSave(rows, parseProjectType(type),
                SpaceFusionStpUtil.getLoginInfo()));
    }

    /**
     * 更新项目
     *
     * @param updateDTO 项目更新信息
     * @return 操作结果
     */
    @Operation(summary = "更新项目", description = "根据项目更新信息修改项目，项目代号保持不变")
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新项目")
    public CommonResponse<Boolean> updateProject(@RequestBody @Valid ProjectUpdateDTO updateDTO) {
        log.info("开始更新项目，项目ID: {}, 项目名称: {}", updateDTO.getId(), updateDTO.getProjectName());
        projectsService.updateProject(updateDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }

    /**
     * 开拓转签约转化（转在研）申请
     *
     * @param requestDTO 待转换的开拓项目ID
     * @return 操作结果
     */
    @Operation(summary = "开拓转签约转化申请", description = "将开拓项目（projectType=1）转为签约转化项目（projectType=2，即在研项目）；当前未接入新审批流，提交即直接完成转换")
    @PostMapping("/applyEstablished")
    @SatPermission(apiDesc = "开拓转签约转化申请")
    public CommonResponse<Boolean> applyEstablished(@RequestBody @Valid ProjectDetailRequestDTO requestDTO) {
        log.info("开始开拓转立项申请，项目ID: {}", requestDTO.getProjectId());
        projectsService.applyDevelopmentToEstablished(requestDTO.getProjectId(), SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }


    /**
     * 分页查询项目列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询项目列表", description = "按查询条件分页查询项目列表；项目类型传 2（签约转化）即查询在研项目列表")
    @PostMapping("/pageQuery")
    @SatPermission(apiDesc = "分页查询项目列表")
    public CommonResponse<Page<ProjectPageVO>> pageQuery(@RequestBody @Valid ProjectPageQueryDTO queryDTO) {
        log.info("开始分页查询项目列表，查询条件: {}", queryDTO);
        return CommonResponse.success(projectsService.listPage(queryDTO));
    }


    /**
     * 查询项目详情
     *
     * @param requestDTO 项目ID
     * @return 项目详情
     */
    @Operation(summary = "查询项目详情", description = "根据项目ID查询项目详情；在研项目额外返回合同总额、是否签署合同、交付时间、支出上限额、目标利润、已收款、到期未收款与三个实际支出额")
    @PostMapping("/detail")
    @SatPermission(apiDesc = "项目详情")
    public CommonResponse<ProjectVO> detail(@RequestBody @Valid ProjectDetailRequestDTO requestDTO) {
        log.info("开始查询项目详情，项目ID: {}", requestDTO.getProjectId());
        return CommonResponse.success(projectsService.getDetail(requestDTO.getProjectId()));
    }


    /**
     * 删除项目
     *
     * @param removeProcessDTO 项目删除请求
     * @return 操作结果
     */
    @Operation(summary = "删除项目", description = "根据项目删除请求删除项目（含审批信息）")
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除项目")
    public CommonResponse<Boolean> deleteProject(@RequestBody @Valid RemoveProcessDTO removeProcessDTO) {
        log.info("开始删除项目，项目ID: {}", removeProcessDTO.getDataId());
        projectsService.deleteProject(removeProcessDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }


    /**
     * 填报项目进展
     * <p>仅「推进中」的项目可填报，且仅项目负责人可填报；每次填报追加一条记录，历史不覆盖。</p>
     *
     * @param reportDTO 进展填报内容（当期进展、下期计划）
     * @return 填报记录ID
     */
    @Operation(summary = "填报项目进展", description = "项目状态为推进中且当前用户为项目负责人时可填报当期进展与下期计划，每次填报追加一条历史记录")
    @PostMapping("/progress/report")
    @SatPermission(apiDesc = "填报项目进展")
    public CommonResponse<Long> reportProgress(@RequestBody @Valid ProjectProgressReportDTO reportDTO) {
        log.info("开始填报项目进展，项目ID: {}", reportDTO.getProjectId());
        Long id = projectsProgressService.reportProgress(reportDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(id);
    }

    /**
     * 查询项目进展记录
     * <p>合并「导入的周进展」与「手工填报的进展」两类数据，按时间升序返回；
     * 通过 {@code source} 区分来源（1-导入，2-手工填报）：
     * 导入记录的内容在 {@code content}、周区间在 {@code periodStartDate} / {@code periodEndDate}；
     * 手工填报记录的内容在 {@code currentProgress}、下期计划在 {@code nextPlan}，周期取填报日。</p>
     *
     * @param requestDTO 项目ID
     * @return 进展记录列表
     */
    @Operation(summary = "查询项目进展记录", description = "根据项目ID查询进展记录，合并导入的周进展与手工填报的进展；source 区分来源（1-导入，2-手工填报）；导入记录内容在 content、手工填报记录内容在 currentProgress；按周期起始日升序")
    @PostMapping("/progress/list")
    @SatPermission(apiDesc = "查询项目进展记录")
    public CommonResponse<List<ProjectProgressVO>> listProgress(@RequestBody @Valid ProjectDetailRequestDTO requestDTO) {
        log.info("开始查询项目进展记录，项目ID: {}", requestDTO.getProjectId());
        return CommonResponse.success(progressTimelineService.listTimelineByProjectId(requestDTO.getProjectId()));
    }


    /**
     * 查询项目进展时间线
     * <p>合并「导入的周进展」与「手工填报的进展」两类数据，按时间升序返回；
     * 通过 {@code source} 区分来源（1-导入，2-手工填报），
     * 手工填报记录没有周区间，周期取填报日，{@code content} 为当期进展、{@code nextPlan} 为下期计划。</p>
     *
     * @param requestDTO 项目ID
     * @return 进展时间线列表
     */
    @Operation(summary = "查询项目进展时间线", description = "根据项目ID查询进展时间线，合并导入的周进展与手工填报的进展；source 区分来源（1-导入，2-手工填报）；手工填报记录的周期取填报日，content 为当期进展、nextPlan 为下期计划；按周期起始日升序")
    @PostMapping("/progress/weekly/list")
    @SatPermission(apiDesc = "查询项目进展时间线")
    public CommonResponse<List<ProjectProgressVO>> listWeeklyProgress(@RequestBody @Valid ProjectDetailRequestDTO requestDTO) {
        log.info("开始查询项目进展时间线，项目ID: {}", requestDTO.getProjectId());
        return CommonResponse.success(progressTimelineService.listTimelineByProjectId(requestDTO.getProjectId()));
    }


    /**
     * 批量查询项目最近一期进展
     * <p>合并「导入的周进展」与「手工填报的进展」后，每个项目取最近的一条，
     * 用于列表页一次性展示「当期主要进展」。</p>
     *
     * @param requestDTO 项目ID列表
     * @return 各项目最近一期的进展列表（无进展记录的项目不出现在结果中）
     */
    @Operation(summary = "批量查询项目最近一期进展", description = "按项目ID列表批量查询每个项目合并后的最近一期进展（导入周进展 + 手工填报），用于列表页展示当期主要进展")
    @PostMapping("/progress/latest/batch")
    @SatPermission(apiDesc = "批量查询项目最近一期进展")
    public CommonResponse<List<ProjectProgressLatestVO>> listLatestProgress(@RequestBody @Valid ProjectProgressLatestBatchDTO requestDTO) {
        log.info("开始批量查询项目最近一期进展，项目数量: {}", requestDTO.getProjectIds().size());
        return CommonResponse.success(progressTimelineService.listLatestByProjectIds(requestDTO.getProjectIds()));
    }


    /**
     * 项目关闭
     * <p>把项目状态置为「转订单」（2）或「关闭」（3）；流转为「转订单」时需传转订单金额。</p>
     *
     * @param closeDTO 关闭信息（项目ID、关闭类型、转订单金额）
     * @return 操作结果
     */
    @Operation(summary = "项目关闭", description = "将项目状态置为转订单（需传转订单金额）或关闭，仅推进中的项目可关闭")
    @PostMapping("/close")
    @SatPermission(apiDesc = "项目关闭")
    public CommonResponse<Boolean> closeProject(@RequestBody @Valid ProjectCloseDTO closeDTO) {
        log.info("开始关闭项目，项目ID: {}, 关闭类型: {}", closeDTO.getProjectId(), closeDTO.getCloseType());
        projectsService.closeProject(closeDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }


    /**
     * 项目下拉列表（计划）
     * <p>仅返回未删除项目；projectType 传入时按项目类型过滤，不传则返回全部类型。</p>
     */
    @SatPermission(apiDesc = "项目下拉列表（计划）")
    @Operation(summary = "项目下拉列表（计划）", description = "查询项目下拉选项，local 为 true 时仅返回本地项目；projectType 传入时按项目类型过滤（1-开拓项目，2-签约转化），不传返回全部类型")
    @PostMapping("/getPlanSelect")
    public CommonResponse<List<VueSelectVO>> getPlanSelect(@RequestParam(required = false) boolean local,
                                                           @RequestParam(required = false) Integer projectType) {
      ProjectTypeEnum type = null;
      if (ObjectUtil.isNotNull(projectType)) {
          type = ProjectTypeEnum.fromValue(projectType);
          if (ObjectUtil.isNull(type)) {
              throw new InvalidParamException("项目类型不合法: " + projectType);
          }
      }
      return CommonResponse.success(projectsService.lambdaQuery()
                .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                .eq(ObjectUtil.isNotNull(type), BProjects::getProjectType, type)
                .eq(BProjects::isFromSync, !local).list().stream().map(item->VueSelectVO.makeVo(item.getProjectNumber(), item.getId()))
              .toList() );

    }

    /**
     * 项目下拉列表
     * <p>返回前端下拉框可用的选项：label=项目名称，value=项目ID，key=项目代号。</p>
     */
    @SatPermission(apiDesc = "项目下拉列表")
    @Operation(summary = "项目下拉列表", description = "查询项目下拉选项，返回项目名称、项目ID与项目代号")
    @GetMapping("/selectList")
    public CommonResponse<List<VueSelectVO>> selectList() {
        log.info("开始查询项目下拉列表");
        return CommonResponse.success(projectsService.options());
    }
}
