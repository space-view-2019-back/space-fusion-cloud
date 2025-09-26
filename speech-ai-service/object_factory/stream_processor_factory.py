"""
流处理器对象池工厂
"""

import logging
import time
from pathlib import Path

import yaml
from pond import PooledObjectFactory, PooledObject

# 删除顶层导入，改为在createInstance中进行延迟导入
# from cli.audio_stream_processor import RealtimeStreamingProcessor

# 配置日志
logger = logging.getLogger('speech_server.stream_factory')


class StreamProcessorFactory(PooledObjectFactory):
    """流处理器对象池工厂"""

    def __init__(self, pooled_maxsize=5, least_one=True):
        """
        初始化流处理器工厂
        
        参数:
            pooled_maxsize: 对象池最大容量
            least_one: 是否至少保留一个对象
        """
        super().__init__(pooled_maxsize=pooled_maxsize, least_one=least_one)

        # 加载配置
        config_path = Path(__file__).parent.parent.absolute() / "config.yaml"
        with open(config_path, 'r', encoding='utf-8') as f:
            self.config = yaml.safe_load(f)

        # 统计信息
        self.create_count = 0
        self.destroy_count = 0
        self.validation_failures = 0
        
        logger.info(f"初始化流处理器对象池，池大小: {pooled_maxsize}")

    def createInstance(self) -> PooledObject:
        """创建流处理器实例"""
        try:
            # 延迟导入，避免循环依赖
            from cli.audio_stream_processor import RealtimeStreamingProcessor
            
            logger.info("创建新的流处理器实例")
            processor = RealtimeStreamingProcessor()
            
            # 设置验证标志
            processor._pool_valid = True
            processor._created_time = time.time()
            
            self.create_count += 1
            
            return PooledObject(processor)

        except Exception as e:
            logger.error(f"创建流处理器失败: {e}", exc_info=True)
            raise

    def destroy(self, pooled_object: PooledObject):
        """销毁流处理器实例"""
        try:
            processor = pooled_object.keeped_object
            logger.info("销毁流处理器实例")

            # 停止处理器
            if hasattr(processor, 'stop'):
                processor.stop()

            del pooled_object
            self.destroy_count += 1

        except Exception as e:
            logger.error(f"销毁流处理器异常: {e}", exc_info=True)

    def reset(self, pooled_object: PooledObject, **kwargs) -> PooledObject:
        """重置流处理器实例"""
        try:
            processor = pooled_object.keeped_object

            # 重置处理器状态
            if hasattr(processor, 'reset_text'):
                processor.reset_text()

            # 确保验证标志为True
            processor._pool_valid = True

            return pooled_object

        except Exception as e:
            logger.error(f"重置流处理器异常: {e}", exc_info=True)
            # 如果重置失败，标记为无效
            pooled_object.keeped_object._pool_valid = False
            self.validation_failures += 1
            return pooled_object

    def validate(self, pooled_object: PooledObject) -> bool:
        """验证流处理器实例是否有效"""
        try:
            processor = pooled_object.keeped_object

            # 检查基本有效性
            if not hasattr(processor, '_pool_valid') or not processor._pool_valid:
                return False

            return True

        except Exception as e:
            logger.error(f"验证流处理器异常: {e}")
            return False
            
    def get_stats(self):
        """获取对象池统计信息"""
        return {
            "created": self.create_count,
            "destroyed": self.destroy_count,
            "validation_failures": self.validation_failures
        } 