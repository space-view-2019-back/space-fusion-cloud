from typing import Optional, Callable

def _handle_speech_start(self, start_ms):
    """处理语音开始事件"""
    with self.segment_lock:
        # 如果之前有未完成的语音段，先完成它
        if self.current_speech_segment is not None:
            self._finalize_current_speech_segment()

        # 创建新的语音段
        self.current_speech_segment = SpeechSegment()
        self.current_speech_segment.set_start_time(start_ms)
        
        # 回调函数在外部通过set_callback和set_detailed_callback方法设置
        # 不再在这里设置

        # 其余代码保持不变... 

def start_processing(self):
    """
    启动音频处理流程，创建并启动VAD处理线程
    音频数据需要通过add_audio_chunk方法从外部提供
    ASR处理在SpeechSegment中自动进行
    回调函数由外部直接设置到SpeechSegment对象上
    
    返回:
        dict: 处理结果
    """
    print("启动流式音频处理流程...")

    # 始终重置历史记录
    self.reset_text()
    
    # 其余代码保持不变... 