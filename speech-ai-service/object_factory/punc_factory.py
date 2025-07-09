"""
标点符号模型对象池工厂
"""

import os
from pathlib import Path

import yaml
from funasr import AutoModel
from pond import PooledObjectFactory, PooledObject


class PuncModelFactory(PooledObjectFactory):
    """标点符号模型对象池工厂"""

    def __init__(self, pooled_maxsize=2, least_one=True):
        """
        初始化标点符号模型工厂
        
        参数:
            pooled_maxsize: 对象池最大容量
            least_one: 是否至少保留一个对象
        """
        super().__init__(pooled_maxsize=pooled_maxsize, least_one=least_one)

        # 加载配置
        config_path = Path(__file__).parent.parent.absolute() / "config.yaml"
        with open(config_path, 'r', encoding='utf-8') as f:
            self.config = yaml.safe_load(f)

        # 提取标点符号模型配置
        self.punc_model_id = self.config['models']['punc']['id']
        self.punc_model_revision = self.config['models']['punc']['revision']
        self.common_config = self.config['models']['common']

        # 构建模型路径
        cache_dir = self.config['models']['cache_dir']
        project_root = Path(__file__).parent.parent.absolute()

        # 将相对路径转换为绝对路径
        if not os.path.isabs(cache_dir):
            cache_dir = str(project_root / cache_dir)

        # 构建标点符号模型的完整路径
        # 根据实际的缓存结构：cache_dir/{org}/{model_name}
        model_org, model_name = self.punc_model_id.split('/', 1)
        self.punc_model_path = os.path.join(
            cache_dir,
            model_org,
            model_name
        )

    def createInstance(self) -> PooledObject:
        """创建标点符号模型实例"""
        try:
            print(f"[Punc Pool] 创建标点符号模型实例: {self.punc_model_id}")
            print(f"[Punc Pool] 使用模型路径: {self.punc_model_path}")

            # 优先使用本地路径，如果不存在则使用模型ID
            model_path = self.punc_model_path if os.path.exists(self.punc_model_path) else self.punc_model_id

            punc_model = AutoModel(
                model=model_path,
                model_revision=self.punc_model_revision if model_path == self.punc_model_id else None,
                **self.common_config
            )

            # 设置验证标志
            punc_model._pool_valid = True

            return PooledObject(punc_model)

        except Exception as e:
            print(f"[Punc Pool] 创建标点符号模型失败: {e}")
            raise

    def destroy(self, pooled_object: PooledObject):
        """销毁标点符号模型实例"""
        try:
            punc_model = pooled_object.keeped_object
            print(f"[Punc Pool] 销毁标点符号模型实例")

            # 清理模型资源
            if hasattr(punc_model, '__del__'):
                punc_model.__del__()

            del pooled_object

        except Exception as e:
            print(f"[Punc Pool] 销毁标点符号模型异常: {e}")

    def reset(self, pooled_object: PooledObject, **kwargs) -> PooledObject:
        """重置标点符号模型实例"""
        try:
            punc_model = pooled_object.keeped_object

            # 重置模型状态（如果有内部缓存等）
            if hasattr(punc_model, 'reset'):
                punc_model.reset()

            # 确保验证标志为True
            punc_model._pool_valid = True

            print(f"[Punc Pool] 重置标点符号模型实例")
            return pooled_object

        except Exception as e:
            print(f"[Punc Pool] 重置标点符号模型异常: {e}")
            # 如果重置失败，标记为无效
            pooled_object.keeped_object._pool_valid = False
            return pooled_object

    def validate(self, pooled_object: PooledObject) -> bool:
        """验证标点符号模型实例是否有效"""
        try:
            punc_model = pooled_object.keeped_object

            # 检查基本有效性
            if not hasattr(punc_model, '_pool_valid'):
                return False

            return punc_model._pool_valid

        except Exception as e:
            print(f"[Punc Pool] 验证标点符号模型异常: {e}")
            return False
