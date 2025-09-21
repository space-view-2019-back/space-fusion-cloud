import re


class StringUtil:
    """字符串处理工具类"""

    @staticmethod
    def remove_repeated_chinese_chars(text: str) -> str:
        """
        移除文本中的重复中文字符（单个字符重复）
        
        Args:
            text (str): 输入文本
            
        Returns:
            str: 去除重复中文字符后的文本
        """
        # ([\u4e00-\u9fff]) 匹配一个中文字符，\1+ 匹配其后面连续的相同中文字符
        return re.sub(r'([\u4e00-\u9fff])\1+', r'\1', text)

    @staticmethod
    def remove_repeated_chinese_words(text: str) -> str:
        """
        移除文本中的重复中文词组（包括2字词、3字词等）
        
        Args:
            text (str): 输入文本
            
        Returns:
            str: 去除重复中文词组后的文本
        """
        # 先处理较长的重复词组（避免短词组匹配干扰长词组）
        # 处理4字词重复
        text = re.sub(r'([\u4e00-\u9fff]{4})\1+', r'\1', text)
        # 处理3字词重复
        text = re.sub(r'([\u4e00-\u9fff]{3})\1+', r'\1', text)
        # 处理2字词重复
        text = re.sub(r'([\u4e00-\u9fff]{2})\1+', r'\1', text)

        return text

    @staticmethod
    def remove_all_chinese_repetitions(text: str) -> str:
        """
        移除文本中所有类型的中文重复（包括单字符和词组重复）
        这是处理结巴情况的综合方法
        
        Args:
            text (str): 输入文本
            
        Returns:
            str: 去除所有重复后的文本
        """
        # 先处理词组重复，再处理单字符重复
        text = StringUtil.remove_repeated_chinese_words(text)
        text = StringUtil.remove_repeated_chinese_chars(text)

        return text
