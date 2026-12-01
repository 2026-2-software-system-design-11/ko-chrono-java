package kochrono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 이번달, 다음달 (초, 중순, 말), 업무용 한자어 달, "11월 말" */
final class RelativeMonthParser {
    private static final Map<String, Long> WORDS = Map.of("지난", -1L, "저번", -1L, "요번", 0L, "이번", 0L, "이", 0L,
            "다음", 1L, "다다음", 2L, "담", 1L);
    private static final Map<String, Components.MonthPart> PART = Map.of(
            "초", Components.MonthPart.START, "중순", Components.MonthPart.MIDDLE, "말", Components.MonthPart.END);

    // "이번달 말", "다음 달 초", "이번달 중순", "다음달", "다음달 이맘때", "월초", "월말". "이번 달력", "이달리아", "이 달걀", "이달의"는 아니다
    // ("다음달력서", "다음달리포트"처럼 낱말이 이어지면 읽는다).
    // "요번 달"은 이번 달이고, 앞에 한글이 없는 "이달", "이 달"도 이번 달이다 ("같이 달"은 아니다)
    private static final Pattern RE = JsRegex.compile(
            "(지난|저번|요번|이번|다다음|다음|담|(?<![가-힣])이)\\s*달(?!(?:력|리기|리아|걀)" + WeekdayParser.WORD_END + "|의)"
                    + "\\s*(초|중순|말|이맘때)?"
                    + "|(?<![가-힣])월(초|말)");
    // "요번", "이"는 원본에 없던 말이라 "달" 뒤에 낱말 끝, 기간 말, 초, 중순, 말, 이맘때가 올 때만 읽는다 ("이 달팽이", "이 달러"는 아니다)
    private static final Pattern NEW_WORD_TAIL = JsRegex.compile(
            "안에|안으로|내로|내내|중|이내|동안|까지|부터|초|중순|말|이맘때|" + WeekdayParser.WORD_END);
    // "11월 말", "12월 초" (absoluteDate의 월 단독과 겹치지만 초, 중순, 말이 있으면 이쪽이 길어서 남는다)
    private static final Pattern ABS_PART = JsRegex.compile("(?<![\\d가-힣])(\\d{1,2})\\s*월\\s*(초|중순|말)");
    // 업무용 한자어 달: "익월 초", "금월 말까지", "전월 실적". "전월세"는 제외
    private static final Pattern FORMAL_MONTH = JsRegex.compile("(?<![가-힣])(금|익|차|전)월(?!세)(?:\\s*(초|중순|말))?");
    private static final Map<String, Long> FORMAL_OFFSET = Map.of("금", 0L, "익", 1L, "차", 1L, "전", -1L);

    private RelativeMonthParser() {
    }

    static List<Fragment> parse(String text) {
        List<Fragment> out = new ArrayList<>();
        for (Matcher m = RE.matcher(text); m.find(); ) {
            Components c = new Components();
            if (m.group(3) != null) {
                c.monthOffset = 0L;
                c.monthPart = PART.get(m.group(3));
            } else {
                int after = text.indexOf('달', m.start(1) + m.group(1).length()) + 1;
                if ((m.group(1).equals("요번") || m.group(1).equals("이"))
                        && !NEW_WORD_TAIL.matcher(text).region(after, text.length()).lookingAt()) {
                    continue;
                }
                c.monthOffset = WORDS.get(m.group(1));
                if ("이맘때".equals(m.group(2))) {
                    c.sameDay = true;
                } else if (m.group(2) != null) {
                    c.monthPart = PART.get(m.group(2));
                }
            }
            out.add(Fragment.of(m, c));
        }
        for (Matcher m = FORMAL_MONTH.matcher(text); m.find(); ) {
            Components c = new Components();
            c.monthOffset = FORMAL_OFFSET.get(m.group(1));
            if (m.group(2) != null) {
                c.monthPart = PART.get(m.group(2));
            }
            out.add(Fragment.of(m, c));
        }
        for (Matcher m = ABS_PART.matcher(text); m.find(); ) {
            Components c = new Components();
            c.month = Integer.parseInt(m.group(1));
            c.monthPart = PART.get(m.group(2));
            out.add(Fragment.of(m, c));
        }
        return out;
    }
}
