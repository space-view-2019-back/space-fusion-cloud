"""
音频处理工具包
"""

from .audio_util import AudioUtil
from .hotwords import get_hotwords
from .string_util import StringUtil

__all__ = [
    'AudioUtil',
    'get_hotwords',
    'StringUtil',
]
