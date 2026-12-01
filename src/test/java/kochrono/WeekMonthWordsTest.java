package kochrono;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 주와 달을 가리키는 말 (SPEC.md, #47). 기준 2026-12-01 (화) 14:00, Asia/Seoul */
class WeekMonthWordsTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final ZonedDateTime TUE = at(2026, 12, 1, 14, 0);

    private static ZonedDateTime at(int y, int m, int d, int h, int mi) {
        return ZonedDateTime.of(y, m, d, h, mi, 0, 0, SEOUL);
    }

    private static List<ParseResult> all(String text, ZonedDateTime ref, WeekStart weekStart) {
        return KoChrono.parseAll(text, ParseOptions.defaults().withReferenceDate(ref).withWeekStart(weekStart));
    }

    private static List<String> texts(String text) {
        return all(text, TUE, WeekStart.MONDAY).stream().map(ParseResult::text).toList();
    }

    @Test @DisplayName("주와 달 뒤에 낱말이 이어지면 읽지 않는다") void insideWords() {
        for (String text : List.of("이번 달력 정리", "이번 주도권 회의", "이번 주안점 정리", "이번 주내 정리", "다음주일정 공유",
                "이번 주의 일기", "이번 달의 목표")) {
            assertEquals(List.of(), texts(text), text);
        }
    }

    @Test @DisplayName("주와 달 뒤의 조사와 기간 말은 읽는다") void particles() {
        assertEquals(List.of("이번 주"), texts("이번 주에 보자"));
        assertEquals(List.of("이번 달"), texts("이번 달은 쉬기"));
        assertEquals(List.of("이번주안에"), texts("이번주안에 정리"));
        assertEquals(List.of("이번 주내로"), texts("이번 주내로 정리"));
        assertEquals(List.of("이번 주"), texts("이번 주내에 정리"));
        assertEquals(List.of("이번 주중으로"), texts("이번 주중으로 정리"));
        assertEquals(List.of("이번 주"), texts("이번 주도 바빠"));
        assertEquals(List.of("이번 주"), texts("이번 주초에 보자"));
        assertEquals(List.of("다음달까지"), texts("다음달까지 정리"));
        assertEquals(List.of("다음주"), texts("다음주 일정 공유"));
        assertEquals(List.of("이번 주"), texts("이번 주 내 정리"));
        assertEquals(List.of("이번 주 내내"), texts("이번 주 내내 바빠"));
    }
}
