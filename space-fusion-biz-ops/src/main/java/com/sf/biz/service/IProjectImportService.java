package com.sf.biz.service;

import com.sf.biz.model.dto.project.ProjectBatchSaveRowDTO;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.project.ProjectImportRowVO;
import com.sf.core.model.bo.user.LoginUserInfo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 项目导入服务
 *
 * @author Wh
 * @since 2026-11-20
 */
public interface IProjectImportService {

    /**
     * 解析项目导入模板，返回逐行数据（不落库）
     * <p>字段集与项目创建 DTO 一致：项目代号、项目名称、项目分类、用户、项目负责人、责任部门、
     * 用户初步诉求、项目类型，以及在研扩展字段（合同总额、是否签署合同、交付时间、
     * 直接/人工/间接支出上限额、目标利润、已收款、到期未收款与直接/人工/间接实际支出额）。</p>
     * <p><b>类型</b>：一次导入只对应一种项目类型。传入 {@code type} 时整批按该类型解析
     * （模板「项目类型」列被覆盖）；不传时按模板「项目类型」列逐行取值。</p>
     *
     * @param file 导入文件
     * @param type 导入类型（在研/市场开拓），为空则取模板「项目类型」列
     * @return 按行解析结果
     */
    List<ProjectImportRowVO> parse(MultipartFile file, ProjectTypeEnum type);

    /**
     * 批量保存导入解析出的项目行
     * <p>逐行校验后统一落库：除「用户初步诉求」外全部必填（含项目代号）；项目类型为
     * 「在研」（签约转化，2）时在研扩展字段必填，「市场开拓」（1）时忽略这些字段；
     * 负责人与责任部门只接受 ID。</p>
     * <p>一次保存只对应一种项目类型：传入 {@code type} 时整批按该类型落库（覆盖行内
     * {@code projectType}）；不传时按行内 {@code projectType} 逐行处理。</p>
     * <p>任一行校验不通过则整批不落库，并汇总全部错误行号与原因返回。</p>
     *
     * @param rows       导入解析行（前端可原样回传）
     * @param type       保存类型（在研/市场开拓），为空则取行内项目类型
     * @param currentUser 当前登录用户
     * @return 落库后的项目ID列表（与入参行序一致）
     */
    List<Long> batchSave(List<ProjectBatchSaveRowDTO> rows, ProjectTypeEnum type, LoginUserInfo currentUser);

}
