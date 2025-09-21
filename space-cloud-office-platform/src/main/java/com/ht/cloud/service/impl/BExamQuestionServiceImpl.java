package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.exam.SaveExamQuestionDTO;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.dao.mapper.BExamQuestionMapper;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.service.IBExamQuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBLevelDictService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 题库题目表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamQuestionServiceImpl extends ServiceImpl<BExamQuestionMapper, BExamQuestion> implements IBExamQuestionService {

    @Autowired
    private IBExamQuestionBankService examQuestionBankService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveData(List<SaveExamQuestionDTO> dtoList) {
        if(CollectionUtil.isEmpty(dtoList)){
            throw new InvalidParamException("参数错误");
        }
        List<BExamQuestion> addData = new ArrayList<>();
        List<BExamQuestion> updateData = new ArrayList<>();
        List<Long> deleteDataIdList = new ArrayList<>();
        //stream校验dtoList里面的所有的bankId是否是一样的
        Long bankIdOne = dtoList.get(0).getBankId();
        if(dtoList.stream().anyMatch(dto -> !dto.getBankId().equals(bankIdOne))){
            throw new InvalidParamException("题库id必须全部一致");
        }
        // 校验是否有题库
        BExamQuestionBank examQuestionBank = examQuestionBankService.lambdaQuery().eq(BExamQuestionBank::getId, bankIdOne).eq(BExamQuestionBank::getDeleteFlag, false).one();
        if(Objects.isNull(examQuestionBank)){
            throw new InvalidParamException("题库不存在");
        }
        if(examQuestionBank.getStatus() != ExamQuestionBankStatusEnum.ON){
            throw new InvalidParamException("题库已禁用");
        }
        // 查询旧数据
        List<BExamQuestion> examQuestionOldList = this.lambdaQuery().eq(BExamQuestion::getBankId, bankIdOne).eq(BExamQuestion::getDeleteFlag, false).list();
        // 组装旧数据id List
        if(CollectionUtil.isNotEmpty(examQuestionOldList)) {
            List<Long> examQuestionOldIdList = examQuestionOldList.stream().map(BExamQuestion::getId).toList();
            deleteDataIdList = dtoList.stream().filter(dto -> Objects.nonNull(dto.getId()) && !examQuestionOldIdList.contains(dto.getId())).map(SaveExamQuestionDTO::getId).toList();
        }
        dtoList.forEach(dto -> {
            if(ExamQuestionTypeEnum.ESSAY.equals(dto.getType())){
                throw new InvalidParamException("暂时不支持问答题！");
            }

            boolean isCreate = Objects.isNull(dto.getId());
            if(!isCreate){
                // 查询是否存在
                BExamQuestion bExamQuestion = this.lambdaQuery().eq(BExamQuestion::getId, dto.getId()).eq(BExamQuestion::getDeleteFlag, false).one();
                if(Objects.isNull(bExamQuestion)){
                    throw new InvalidParamException("编辑的题目不存在,id：" + dto.getId());
                }
            }

            if (isCreate) {
                BExamQuestion bExamQuestion = dto.transEty();
                addData.add(bExamQuestion);
            } else {
                BExamQuestion bExamQuestion = dto.transUpdateEty();
                updateData.add(bExamQuestion);
            }
        });
        // 保存数据
        if(CollectionUtil.isNotEmpty(addData)){
            boolean saveBatch = this.saveBatch(addData);
            if(!saveBatch){
                throw new InvalidParamException("保存失败");
            }
        }
        if(CollectionUtil.isNotEmpty(updateData)){
            boolean updateBatch = this.updateBatchById(updateData);
            if(!updateBatch){
                throw new InvalidParamException("保存失败2");
            }
        }
        if(CollectionUtil.isNotEmpty(deleteDataIdList)){
            // 逻辑删除需要删除的数据
            boolean delete = this.lambdaUpdate().in(BExamQuestion::getId, deleteDataIdList).update(new BExamQuestion().setDeleteFlag(true));
            if(!delete){
                throw new InvalidParamException("删除数据失败");
            }
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteData(List<Long> idList) {
        if(CollectionUtil.isEmpty(idList)){
            throw new InvalidParamException("参数错误");
        }
        //校验是否存在
        List<BExamQuestion> examQuestionList = this.lambdaQuery().in(BExamQuestion::getId, idList).eq(BExamQuestion::getDeleteFlag, false).list();
        if(CollectionUtil.isEmpty(examQuestionList)){
            throw new InvalidParamException("删除的所有题目不存在");
        }
        if(examQuestionList.size()!= idList.size()){
            // 找出不存在的id
            List<Long> notExistId = idList.stream().filter(id -> examQuestionList.stream().noneMatch(examQuestion -> examQuestion.getId().equals(id))).toList();
            throw new InvalidParamException("删除的题目不存在,id：" + notExistId);
        }
        // 逻辑删除
        boolean update = this.lambdaUpdate().in(BExamQuestion::getId, idList).update(new BExamQuestion().setDeleteFlag(true));
        if(!update){
            throw new InvalidParamException("删除失败");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<List<BExamQuestion>> questionList(Long bankId) {
        List<BExamQuestion> list = this.lambdaQuery().eq(BExamQuestion::getBankId, bankId).eq(BExamQuestion::getDeleteFlag, false).list();
        if(CollectionUtil.isNotEmpty(list)){
            // 按照题型code排序,从小到大
            list.sort(Comparator.comparingInt(vo -> vo.getType().getCode()));
        }
        return CommonResponse.success(list);
    }
}
