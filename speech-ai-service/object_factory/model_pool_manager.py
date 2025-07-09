"""
模型对象池管理器
统一管理所有模型的对象池
"""

from pond import Pond

from .asr_factory import AsrModelFactory
from .asr_integrated_factory import AsrIntegratedModelFactory
from .asr_streaming_factory import AsrStreamingModelFactory
from .punc_factory import PuncModelFactory
from .vad_factory import VadModelFactory


class ModelPoolManager:
    """模型对象池管理器"""

    def __init__(self):
        """初始化对象池管理器"""
        # 创建对象池
        self.pond = Pond(
            borrowed_timeout=300,  # 5分钟超时
            time_between_eviction_runs=600,  # 10分钟清理一次
            thread_daemon=True,
            eviction_weight=0.8
        )

        # 创建工厂实例
        self.asr_factory = AsrModelFactory(pooled_maxsize=1, least_one=False)
        self.asr_streaming_factory = AsrStreamingModelFactory(pooled_maxsize=1, least_one=False)
        self.asr_integrated_factory = AsrIntegratedModelFactory(pooled_maxsize=1, least_one=False)  # 一体化模型比较重，池大小设为1
        self.vad_factory = VadModelFactory(pooled_maxsize=1, least_one=False)
        self.punc_factory = PuncModelFactory(pooled_maxsize=1, least_one=False)

        # 注册工厂到对象池
        self.pond.register(self.asr_factory, name="asr")
        self.pond.register(self.asr_streaming_factory, name="asr_streaming")
        self.pond.register(self.asr_integrated_factory, name="asr_integrated")
        self.pond.register(self.vad_factory, name="vad")
        self.pond.register(self.punc_factory, name="punc")

        print("[Model Pool] 模型对象池管理器初始化完成")

    def get_asr_model(self):
        """获取ASR模型"""
        return self.pond.borrow(name="asr")

    def return_asr_model(self, pooled_object):
        """归还ASR模型"""
        self.pond.recycle(pooled_object, name="asr")

    def get_asr_streaming_model(self):
        """获取流式ASR模型"""
        return self.pond.borrow(name="asr_streaming")

    def return_asr_streaming_model(self, pooled_object):
        """归还流式ASR模型"""
        self.pond.recycle(pooled_object, name="asr_streaming")

    def get_asr_integrated_model(self):
        """获取ASR一体化模型"""
        return self.pond.borrow(name="asr_integrated")

    def return_asr_integrated_model(self, pooled_object):
        """归还ASR一体化模型"""
        self.pond.recycle(pooled_object, name="asr_integrated")

    def get_vad_model(self):
        """获取VAD模型"""
        return self.pond.borrow(name="vad")

    def return_vad_model(self, pooled_object):
        """归还VAD模型"""
        self.pond.recycle(pooled_object, name="vad")

    def get_punc_model(self):
        """获取标点符号模型"""
        return self.pond.borrow(name="punc")

    def return_punc_model(self, pooled_object):
        """归还标点符号模型"""
        self.pond.recycle(pooled_object, name="punc")

    def clear_all_pools(self):
        """清理所有对象池"""
        self.pond.clear(name="asr")
        self.pond.clear(name="asr_streaming")
        self.pond.clear(name="asr_integrated")
        self.pond.clear(name="vad")
        self.pond.clear(name="punc")
        print("[Model Pool] 已清理所有模型对象池")


# 全局对象池管理器实例
_pool_manager = None


def get_model_pool_manager():
    """获取全局模型对象池管理器实例"""
    global _pool_manager
    if _pool_manager is None:
        _pool_manager = ModelPoolManager()
    return _pool_manager
