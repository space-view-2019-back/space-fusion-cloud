"""
对象池使用示例
展示如何使用模型对象池管理器
"""

from object_factory import get_model_pool_manager


def example_usage():
    """对象池使用示例"""
    
    # 获取全局对象池管理器
    pool_manager = get_model_pool_manager()
    
    print("=" * 50)
    print("模型对象池使用示例")
    print("=" * 50)
    
    # 使用ASR模型
    print("\n1. 使用ASR模型:")
    asr_pooled_object = pool_manager.get_asr_model()
    asr_model = asr_pooled_object.use()  # 获取实际的模型对象
    print(f"借用ASR模型: {type(asr_model).__name__}")
    
    # 使用完毕后归还
    pool_manager.return_asr_model(asr_pooled_object)
    print("ASR模型已归还")
    
    # 使用流式ASR模型
    print("\n2. 使用流式ASR模型:")
    streaming_pooled_object = pool_manager.get_asr_streaming_model()
    streaming_model = streaming_pooled_object.use()
    print(f"借用流式ASR模型: {type(streaming_model).__name__}")
    
    # 使用完毕后归还
    pool_manager.return_asr_streaming_model(streaming_pooled_object)
    print("流式ASR模型已归还")
    
    # 使用ASR一体化模型
    print("\n3. 使用ASR一体化模型 (集成VAD+ASR+PUNC+SPK):")
    integrated_pooled_object = pool_manager.get_asr_integrated_model()
    integrated_model = integrated_pooled_object.use()
    print(f"借用ASR一体化模型: {type(integrated_model).__name__}")
    
    # 使用完毕后归还
    pool_manager.return_asr_integrated_model(integrated_pooled_object)
    print("ASR一体化模型已归还")
    
    # 使用VAD模型
    print("\n4. 使用VAD模型:")
    vad_pooled_object = pool_manager.get_vad_model()
    vad_model = vad_pooled_object.use()
    print(f"借用VAD模型: {type(vad_model).__name__}")
    
    # 使用完毕后归还
    pool_manager.return_vad_model(vad_pooled_object)
    print("VAD模型已归还")
    
    # 使用标点符号模型
    print("\n5. 使用标点符号模型:")
    punc_pooled_object = pool_manager.get_punc_model()
    punc_model = punc_pooled_object.use()
    print(f"借用标点符号模型: {type(punc_model).__name__}")
    
    # 使用完毕后归还
    pool_manager.return_punc_model(punc_pooled_object)
    print("标点符号模型已归还")
    
    print("\n=" * 50)
    print("所有模型已正确借用和归还")
    print("=" * 50)


if __name__ == "__main__":
    example_usage() 