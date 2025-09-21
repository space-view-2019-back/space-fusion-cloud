"""
ASR一体化模型对象池工厂
集成VAD、ASR、标点符号和说话人识别功能
"""

import os
from pathlib import Path

import yaml
from funasr import AutoModel
from pond import PooledObjectFactory, PooledObject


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
        self.vad_config = self.config['models']['vad']['config']
        self.punc_model_id = self.config['models']['punc']['id']
        self.punc_model_revision = self.config['models']['punc']['revision']
        self.spk_model_id = self.config['models']['spk']['id']
        self.spk_model_revision = self.config['models']['spk']['revision']
        self.common_config = self.config['models']['common']

        # 构建模型路径
        cache_dir = self.config['models']['cache_dir']
        project_root = Path(__file__).parent.parent.absolute()

        # 将相对路径转换为绝对路径
        if not os.path.isabs(cache_dir):
            cache_dir = str(project_root / cache_dir)

        # 构建各个模型的完整路径
        # 根据实际的缓存结构：cache_dir/{org}/{model_name}

        # ASR模型路径
        asr_org, asr_name = self.asr_model_id.split('/', 1)
        self.asr_model_path = os.path.join(
            cache_dir,
            asr_org,
            asr_name
        )

        # VAD模型路径
        vad_org, vad_name = self.vad_model_id.split('/', 1)
        self.vad_model_path = os.path.join(
            cache_dir,
            vad_org,
            vad_name
        )

        # 标点符号模型路径
        punc_org, punc_name = self.punc_model_id.split('/', 1)
        self.punc_model_path = os.path.join(
            cache_dir,
            punc_org,
            punc_name
        )

        # 说话人识别模型路径
        spk_org, spk_name = self.spk_model_id.split('/', 1)
        self.spk_model_path = os.path.join(
            cache_dir,
            spk_org,
            spk_name
        )

    def createInstance(self) -> PooledObject:
        """创建ASR一体化模型实例"""
        try:
            print(f"[ASR Integrated Pool] 创建ASR一体化模型实例: {self.asr_model_id}")
            print(f"[ASR Integrated Pool] 集成VAD: {self.vad_model_id}")
            print(f"[ASR Integrated Pool] 集成PUNC: {self.punc_model_id}")
            print(f"[ASR Integrated Pool] 集成SPK: {self.spk_model_id}")

            # 优先使用本地路径，如果不存在则使用模型ID
            asr_model_path = self.asr_model_path if os.path.exists(self.asr_model_path) else self.asr_model_id
            vad_model_path = self.vad_model_path if os.path.exists(self.vad_model_path) else self.vad_model_id
            punc_model_path = self.punc_model_path if os.path.exists(self.punc_model_path) else self.punc_model_id
            spk_model_path = self.spk_model_path if os.path.exists(self.spk_model_path) else self.spk_model_id

            print(f"[ASR Integrated Pool] 使用ASR模型路径: {asr_model_path}")
            print(f"[ASR Integrated Pool] 使用VAD模型路径: {vad_model_path}")
            print(f"[ASR Integrated Pool] 使用PUNC模型路径: {punc_model_path}")
            print(f"[ASR Integrated Pool] 使用SPK模型路径: {spk_model_path}")

            asr_integrated_model = AutoModel(
                model=asr_model_path,
                model_revision=self.asr_model_revision if asr_model_path == self.asr_model_id else None,
                vad_model=vad_model_path,
                vad_model_revision=self.vad_model_revision if vad_model_path == self.vad_model_id else None,
                vad_kwargs=self.vad_config,
                punc_model=punc_model_path,
                punc_model_revision=self.punc_model_revision if punc_model_path == self.punc_model_id else None,
                spk_model=spk_model_path,
                spk_model_revision=self.spk_model_revision if spk_model_path == self.spk_model_id else None,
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
