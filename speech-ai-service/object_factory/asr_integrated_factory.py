"""
ASR一体化模型对象池工厂
集成VAD、ASR、标点符号和说话人识别功能
"""

from pond import PooledObjectFactory, PooledObject
from funasr import AutoModel
from pathlib import Path
import yaml


class AsrIntegratedModelFactory(PooledObjectFactory):
    """ASR一体化模型对象池工厂"""
    
    def __init__(self, pooled_maxsize=2, least_one=True):
        """
        初始化ASR一体化模型工厂
        
        参数:
            pooled_maxsize: 对象池最大容量
            least_one: 是否至少保留一个对象
        """
        super().__init__(pooled_maxsize=pooled_maxsize, least_one=least_one)
        
        # 加载配置
        config_path = Path(__file__).parent.parent.absolute() / "config.yaml"
        with open(config_path, 'r', encoding='utf-8') as f:
            self.config = yaml.safe_load(f)
            
        # 提取各个模型配置
        self.asr_model_id = self.config['models']['asr']['id']
        self.asr_model_revision = self.config['models']['asr']['revision']
        self.vad_model_id = self.config['models']['vad']['id']
        self.vad_model_revision = self.config['models']['vad']['revision']
        self.punc_model_id = self.config['models']['punc']['id']
        self.punc_model_revision = self.config['models']['punc']['revision']
        self.spk_model_id = self.config['models']['spk']['id']
        self.spk_model_revision = self.config['models']['spk']['revision']
        self.common_config = self.config['models']['common']
    
    def createInstance(self) -> PooledObject:
        """创建ASR一体化模型实例"""
        try:
            print(f"[ASR Integrated Pool] 创建ASR一体化模型实例: {self.asr_model_id}")
            print(f"[ASR Integrated Pool] 集成VAD: {self.vad_model_id}")
            print(f"[ASR Integrated Pool] 集成PUNC: {self.punc_model_id}")
            print(f"[ASR Integrated Pool] 集成SPK: {self.spk_model_id}")
            
            asr_integrated_model = AutoModel(
                model=self.asr_model_id,
                model_revision=self.asr_model_revision,
                vad_model=self.vad_model_id,
                vad_model_revision=self.vad_model_revision,
                vad_kwargs={"max_single_segment_time": 60000},  # VAD模型最大切割音频时长：控制单个语音片段的最大长度，单位为毫秒
                punc_model=self.punc_model_id,
                punc_model_revision=self.punc_model_revision,
                spk_model=self.spk_model_id,
                spk_model_revision=self.spk_model_revision,
                **self.common_config
            )
            
            # 设置验证标志
            asr_integrated_model._pool_valid = True
            
            return PooledObject(asr_integrated_model)
            
        except Exception as e:
            print(f"[ASR Integrated Pool] 创建ASR一体化模型失败: {e}")
            raise
    
    def destroy(self, pooled_object: PooledObject):
        """销毁ASR一体化模型实例"""
        try:
            asr_integrated_model = pooled_object.keeped_object
            print(f"[ASR Integrated Pool] 销毁ASR一体化模型实例")
            
            # 清理模型资源
            if hasattr(asr_integrated_model, '__del__'):
                asr_integrated_model.__del__()
            
            del pooled_object
            
        except Exception as e:
            print(f"[ASR Integrated Pool] 销毁ASR一体化模型异常: {e}")
    
    def reset(self, pooled_object: PooledObject, **kwargs) -> PooledObject:
        """重置ASR一体化模型实例"""
        try:
            asr_integrated_model = pooled_object.keeped_object
            
            # 重置模型状态（如果有内部缓存等）
            if hasattr(asr_integrated_model, 'reset'):
                asr_integrated_model.reset()
            
            # 确保验证标志为True
            asr_integrated_model._pool_valid = True
            
            print(f"[ASR Integrated Pool] 重置ASR一体化模型实例")
            return pooled_object
            
        except Exception as e:
            print(f"[ASR Integrated Pool] 重置ASR一体化模型异常: {e}")
            # 如果重置失败，标记为无效
            pooled_object.keeped_object._pool_valid = False
            return pooled_object
    
    def validate(self, pooled_object: PooledObject) -> bool:
        """验证ASR一体化模型实例是否有效"""
        try:
            asr_integrated_model = pooled_object.keeped_object
            
            # 检查基本有效性
            if not hasattr(asr_integrated_model, '_pool_valid'):
                return False
            
            return asr_integrated_model._pool_valid
            
        except Exception as e:
            print(f"[ASR Integrated Pool] 验证ASR一体化模型异常: {e}")
            return False 