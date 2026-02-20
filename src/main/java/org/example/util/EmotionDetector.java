/**
 * 情绪识别工具类,基于关键词简单判断情绪
 */
package org.example.util;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class EmotionDetector {

    public enum EmotionType {
        SAD, ANGRY, ANXIOUS, NEUTRAL
    }

    public EmotionType detect(String text) {
        String lower = text.toLowerCase();
        if (Pattern.compile("(难过|伤心|痛苦|哭|泪|悲伤)").matcher(lower).find()) {
            return EmotionType.SAD;
        } else if (Pattern.compile("(生气|愤怒|气死|火大|不爽)").matcher(lower).find()) {
            return EmotionType.ANGRY;
        } else if (Pattern.compile("(焦虑|担心|睡不着|紧张|恐慌)").matcher(lower).find()) {
            return EmotionType.ANXIOUS;
        } else {
            return EmotionType.NEUTRAL;
        }
    }
}