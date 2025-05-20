"""
音频处理工具包
"""

from .audio_util import AudioUtil
from .hotwords import get_hotwords

__all__ = [
    'AudioUtil',
    'get_hotwords'
]
