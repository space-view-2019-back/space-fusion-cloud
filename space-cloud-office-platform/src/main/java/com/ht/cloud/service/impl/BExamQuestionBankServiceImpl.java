package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.dao.mapper.BExamQuestionBankMapper;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBExamQuestionService;
import com.ht.cloud.service.IBLevelDictService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 考试题库表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamQuestionBankServiceImpl extends ServiceImpl<BExamQuestionBankMapper, BExamQuestionBank> implements IBExamQuestionBankService {


    @Autowired
    private BExamQuestionBankMapper examQuestionBankMapper;

    @Autowired
    private IBExamPaperQuestionService examPaperQuestionService;

    @Autowired
    private IBExamQuestionService examQuestionService;

    @Autowired
    private IBLevelDictService levelDictService;

    /**
     * 保存或更新题库
     * @param saveExamQuestionBankDTO
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveData(SaveExamQuestionBankDTO saveExamQuestionBankDTO) {
        // 是否为创建
        boolean isCreate = Objects.isNull(saveExamQuestionBankDTO.getId());

        if(!isCreate){
            // 查询是否存在
            BExamQuestionBank examQuestionBankOld = this.lambdaQuery().eq(BExamQuestionBank::getId, saveExamQuestionBankDTO.getId()).eq(BExamQuestionBank::getDeleteFlag, false).one();
            if(examQuestionBankOld == null){
                throw new InvalidParamException("题库不存在");
            }
        }

        BLevelDict category = levelDictService.lambdaQuery().eq(BLevelDict::getId,saveExamQuestionBankDTO.getCategoryId()).eq(BLevelDict::isDelete, false).eq(BLevelDict::getDictType, LevelDictTypeEnum.QUESTION_BANK).one();
        if(category == null){
            throw new InvalidParamException("题库分类不存在");
        }


        // 校验题库名称是否存在
        if(isCreate) {
            BExamQuestionBank examQuestionBankOld = this.lambdaQuery().eq(BExamQuestionBank::getName, saveExamQuestionBankDTO.getName()).eq(BExamQuestionBank::getDeleteFlag, false).one();
            if(Objects.nonNull(examQuestionBankOld)){
                throw new InvalidParamException("题库名称已存在");
            }
        } else {
            BExamQuestionBank examQuestionBankOld = this.lambdaQuery().eq(BExamQuestionBank::getName, saveExamQuestionBankDTO.getName()).eq(BExamQuestionBank::getDeleteFlag, false).ne(BExamQuestionBank::getId, saveExamQuestionBankDTO.getId()).one();
            if(Objects.nonNull(examQuestionBankOld)){
                throw new InvalidParamException("题库名称已存在");
            }
        }

        if(isCreate){
            BExamQuestionBank bExamQuestionBank = saveExamQuestionBankDTO.transEty();
            // 创建
            boolean save = save(bExamQuestionBank);
            if(!save){
                throw new InvalidParamException("创建失败");
            }
        }else{
            BExamQuestionBank bExamQuestionBank = saveExamQuestionBankDTO.transUpdateEty();
            // 更新
            boolean update = this.lambdaUpdate().eq(BExamQuestionBank::getId, saveExamQuestionBankDTO.getId()).update(bExamQuestionBank);
            if(!update){
                throw new InvalidParamException("更新失败");
            }
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteData(Long id) {
        // 查询是否存在
        BExamQuestionBank examQuestionBankOld = this.lambdaQuery().eq(BExamQuestionBank::getId, id).eq(BExamQuestionBank::getDeleteFlag, false).one();
        if(examQuestionBankOld == null){
            throw new InvalidParamException("题库不存在");
        }
        // 当前用户是创建人或者是管理员才能删除
        boolean isCreator = SpaceFusionStpUtil.getLoginId().equals(examQuestionBankOld.getCreateUserId());
        boolean isAdmin = !SpaceFusionStpUtil.isCommonUser();

        if(!isCreator && !isAdmin) {
            throw new InvalidParamException("无权限删除，必须是创建人或者管理员才能删除！");
        }
        // 逻辑删除
        boolean update = this.lambdaUpdate().eq(BExamQuestionBank::getId, id).update(new BExamQuestionBank().setDeleteFlag(true));
        if(!update){
            throw new InvalidParamException("删除失败");
        }
        // 删除所有题目
        examQuestionService.lambdaUpdate().eq(BExamQuestion::getBankId, id).update(new BExamQuestion().setDeleteFlag(true));
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> switchStatus(SaveExamQuestionBankSwitchStatusDTO dto) {
        BExamQuestionBank examQuestionBankOld = this.lambdaQuery().eq(BExamQuestionBank::getId, dto.getId()).eq(BExamQuestionBank::getDeleteFlag, false).one();
        if(examQuestionBankOld == null){
            throw new InvalidParamException("题库不存在");
        }
        boolean update = this.lambdaUpdate().eq(BExamQuestionBank::getId, dto.getId()).update(new BExamQuestionBank().setStatus(dto.getStatus()));
        if(!update){
            throw new InvalidParamException("更新失败");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<Page<ExamQuestionBankPageVo>> listPage(QueryExamQuestionBankDTO dto) {
        // 普通用户只能看自己创建的题库
        if(SpaceFusionStpUtil.isCommonUser()){
            dto.setWhetherMyCreate(true);
        }
        dto.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
        Page<ExamQuestionBankPageVo> examQuestionBankPageVoPage = examQuestionBankMapper.listPage(dto);
        List<ExamQuestionBankPageVo> records = examQuestionBankPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return CommonResponse.success(examQuestionBankPageVoPage);
        }
        // 查询试卷数量
        List<Long> bankIdList = records.stream().map(ExamQuestionBankPageVo::getId).toList();
        List<BExamPaperQuestion> examPaperQuestionList = examPaperQuestionService.lambdaQuery().in(BExamPaperQuestion::getBankId, bankIdList).list();

        List<BExamQuestion> examQuestionList = examQuestionService.lambdaQuery().in(BExamQuestion::getBankId, bankIdList).list();

        Map<Long, List<BExamPaperQuestion>> bankIdMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(examPaperQuestionList)){
            // 先按照题库id分组
            bankIdMap.putAll(examPaperQuestionList.stream().collect(Collectors.groupingBy(BExamPaperQuestion::getBankId)));
        }

        Map<Long, List<BExamQuestion>> bankIdExamQuestionMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(examQuestionList)){
            // 按照题库id分组
            bankIdExamQuestionMap.putAll(examQuestionList.stream().collect(Collectors.groupingBy(BExamQuestion::getBankId)));
        }

        records.forEach(examQuestionBankPageVo -> {
            // 统计每组的试卷数量
            List<BExamPaperQuestion> examPaperQuestionListIn = bankIdMap.get(examQuestionBankPageVo.getId());
            if(CollectionUtil.isNotEmpty(examPaperQuestionListIn)){
                long paperNum = examPaperQuestionListIn.stream().map(BExamPaperQuestion::getPaperId).distinct().count();
                examQuestionBankPageVo.setPaperNum(paperNum);
            } else {
                examQuestionBankPageVo.setPaperNum(0L);
            }

            List<BExamQuestion> examQuestionListIn = bankIdExamQuestionMap.get(examQuestionBankPageVo.getId());
            if(CollectionUtil.isNotEmpty(examQuestionListIn)){
                long questionNum = examQuestionListIn.size();
                examQuestionBankPageVo.setQuestionNum(questionNum);
            } else {
                examQuestionBankPageVo.setQuestionNum(0L);
            }

        });

        return CommonResponse.success(examQuestionBankPageVoPage);
    }
}
