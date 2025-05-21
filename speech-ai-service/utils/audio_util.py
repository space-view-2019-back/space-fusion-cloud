import ffmpeg


class AudioUtil:
    """
    音频工具类，封装常用的音频处理操作
    """

    @staticmethod
    def convert_to_wav(audio_file):
        """
        将音频文件转换为WAV格式字节流

        参数:
            audio_file (str): 输入音频文件路径

        返回:
            tuple: (audio_bytes, _) 音频字节数据和stderr
        """
        audio_bytes, stderr = (
            ffmpeg.input(audio_file, threads=0)
            .output("-", format="wav", acodec="pcm_s16le", ac=1, ar=16000)
            .run(cmd=["ffmpeg", "-nostdin"], capture_stdout=True, capture_stderr=True)
        )
        return audio_bytes, stderr

    @staticmethod
    def ms_to_samples(ms, sample_rate=16000):
        """
        将毫秒转换为采样点数

        参数:
            ms (int): 毫秒数
            sample_rate (int): 采样率，默认16000Hz

        返回:
            int: 采样点数
        """
        return int(ms / 1000 * sample_rate)

    @staticmethod
    def milliseconds_to_timecode(milliseconds):
        """
        将毫秒时间转换为时间码字符串

        参数:
            milliseconds (int): 毫秒时间戳

        返回:
            str: 时间码字符串，格式为 "HH:MM:SS.mmm"
        """
        hours = milliseconds // 3600000
        minutes = (milliseconds % 3600000) // 60000
        seconds = (milliseconds % 60000) // 1000
        ms = milliseconds % 1000
        return f"{hours:02d}:{minutes:02d}:{seconds:02d}.{ms:03d}"
