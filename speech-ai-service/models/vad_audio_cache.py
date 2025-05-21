import math
from collections import deque

import numpy as np

from utils import AudioUtil


class VadAudioCacheError(Exception):
    """VAD音频缓存异常类"""
    pass


class VadAudioCache:
    """VAD音频缓存类，用于缓存最近的音频数据并根据绝对时间戳检索数据"""

    def __init__(self, max_chunks, chunk_size_ms, sample_rate):
        """
        初始化VAD音频缓存
        
        参数:
            max_chunks: 最大缓存块数量
            chunk_size_ms: 每个块的时长(毫秒)
            sample_rate: 音频采样率
        """
        self.cache = deque(maxlen=max_chunks)  # 音频数据缓存队列
        self.chunk_size_ms = chunk_size_ms  # 每个块的时长
        self.sample_rate = sample_rate  # 采样率
        self.start_time_ms = 0  # 缓存中最旧数据的绝对时间
        self.end_time_ms = 0  # 缓存中最新数据的绝对时间

    def add_chunk(self, audio_chunk):
        """
        添加音频块到缓存
        
        参数:
            audio_chunk: 要添加的音频数据
        """
        self.cache.append(audio_chunk)

        # 第一次添加数据时初始化时间
        if len(self.cache) == 1:
            self.start_time_ms = 0
            self.end_time_ms = self.chunk_size_ms
        else:
            # 如果队列已满并添加新块，需要更新起始时间
            if len(self.cache) == self.cache.maxlen:
                self.start_time_ms += self.chunk_size_ms

            self.end_time_ms += self.chunk_size_ms

    def get_audio_by_time(self, start_ms, end_ms):
        """
        根据绝对时间戳获取音频片段
        
        参数:
            start_ms: 起始时间(毫秒)
            end_ms: 结束时间(毫秒)
            
        返回:
            np.ndarray: 提取的音频片段
            
        抛出:
            VadAudioCacheError: 当时间戳不在缓存范围内时
        """
        # 检查时间戳是否在缓存范围内
        if start_ms == -1 or end_ms == -1:
            raise VadAudioCacheError(f"无效的时间戳：起始点={start_ms}ms，结束点={end_ms}ms")

        # 确保时间范围有效且在缓存范围内
        if start_ms < self.start_time_ms or end_ms > self.end_time_ms:
            error_msg = f"请求的时间范围 ({start_ms}ms-{end_ms}ms) 超出缓存范围 ({self.start_time_ms}ms-{self.end_time_ms}ms)"
            print(f"\r[VAD缓存] {error_msg}", flush=True)
            raise VadAudioCacheError(error_msg)

        # 计算在缓存中的索引
        start_idx = (start_ms - self.start_time_ms) // self.chunk_size_ms
        end_idx = math.ceil((end_ms - self.start_time_ms) / self.chunk_size_ms)  # 向上取整

        # 提取并连接相关音频块
        audio_chunks = list(self.cache)[start_idx:end_idx]

        # 计算具体的采样点偏移
        # 计算相对于提取块开始的偏移量，而不是整个缓存
        start_offset_ms = start_ms - (self.start_time_ms + start_idx * self.chunk_size_ms)
        end_offset_ms = end_ms - (self.start_time_ms + start_idx * self.chunk_size_ms)

        start_sample = AudioUtil.ms_to_samples(start_offset_ms, self.sample_rate)
        end_sample = AudioUtil.ms_to_samples(end_offset_ms, self.sample_rate)

        # 先将所有音频块拼接成一个连续数组
        all_audio = np.concatenate(audio_chunks)

        # 直接在完整数组上截取所需部分
        return all_audio[start_sample:end_sample]

    def clear(self):
        """清空缓存"""
        self.cache.clear()
        self.start_time_ms = 0
        self.end_time_ms = 0
