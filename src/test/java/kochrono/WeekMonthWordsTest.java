package kochrono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 주와 달을 가리키는 말 (SPEC.md, #47). 기준 2026-12-01 (화) 14:00, Asia/Seoul */
class WeekMonthWordsTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final ZonedDateTime TUE = at(2026, 12, 1, 14, 0);
    private static final ZonedDateTime FRI = at(2026, 10, 30, 14, 0); // SPEC.md의 기준
    private static final ZonedDateTime SAT = at(2026, 11, 14, 15, 23); // planning-pet-app T-PARSE-25의 기준

    private static ZonedDateTime at(int y, int m, int d, int h, int mi) {
        return ZonedDateTime.of(y, m, d, h, mi, 0, 0, SEOUL);
    }

    private static List<ParseResult> all(String text, ZonedDateTime ref, WeekStart weekStart) {
        return KoChrono.parseAll(text, ParseOptions.defaults().withReferenceDate(ref).withWeekStart(weekStart));
    }

    /** 첫 결과의 글, 날짜, 끝, 시각 여부. 없으면 빈 목록 */
    private static List<Object> read(String text, ZonedDateTime ref, WeekStart weekStart) {
        List<ParseResult> rs = all(text, ref, weekStart);
        ParseResult r = rs.isEmpty() ? null : rs.get(0);
        return r == null ? List.of() : Arrays.asList(r.text(), r.date(), r.end(), r.hasTime());
    }

    private static List<String> texts(String text) {
        return all(text, TUE, WeekStart.MONDAY).stream().map(ParseResult::text).toList();
    }

    @Test @DisplayName("주와 달 뒤에 낱말이 이어지면 읽지 않는다") void insideWords() {
        for (String text : List.of("이번 달력 정리", "이번 주도권 회의", "이번 주안점 정리", "이번 주내 정리", "이번주내당근지원",
                "이번 주의 일기", "이번 달의 목표", "이번 주소가 바뀜", "이번 달력을 사자", "이번 주도적으로")) {
            assertEquals(List.of(), texts(text), text);
        }
    }

    /** 결과를 develop(bf589fd)에서 뽑은 값과 같은 꼴로: [글@자리 날짜 end 끝] */
    private static String shown(String text) {
        StringBuilder out = new StringBuilder();
        for (ParseResult r : all(text, TUE, WeekStart.MONDAY)) {
            out.append('[').append(r.text()).append('@').append(r.index()).append(' ').append(r.date().toLocalDateTime())
                    .append(r.end() != null ? " end " + r.end().toLocalDateTime() : "").append(r.hasTime() ? " t" : "").append(']');
        }
        return out.toString();
    }

    @Test @DisplayName("주와 달 뒤에 제목을 붙여 써도 develop(bf589fd)처럼 읽는다") void glued() {
        Map<String, List<String>> cases = Map.of(
                "[이번주안에@0 2026-12-01T14:00 end 2026-12-06T23:59]", List.of("이번주안에당근지원"),
                "[다음주@0 2026-12-07T00:00]", List.of("다음주회의", "다음주일정", "다음주에당근지원", "다음주는당근지원",
                        "다음주도당근지원", "다음주랑당근지원", "다음주부터당근지원", "다음주쯤당근지원", "다음주초당근지원", "다음주중에당근지원",
                        "다음주금 당근 지원", "다음주제출", "다음주소풍", "다음주인터뷰", "다음주식사", "다음주문화의날"),
                "[이번주@0 2026-11-30T00:00]", List.of("이번주과제", "이번주당근지원", "이번주중당근지원", "이번주동안당근지원"),
                "[이번달@0 2026-12-01T00:00]", List.of("이번달월세", "이번달당근지원"),
                "[다음달@0 2027-01-01T00:00]", List.of("다음달여행", "다음달당근지원", "다음달중당근지원", "다음달부터당근지원",
                        "다음달리포트", "다음달력서"));
        cases.forEach((want, texts) -> texts.forEach(text -> assertEquals(want, shown(text), text)));
        for (String[] c : new String[][] {{"이번주내로당근지원", "[이번주내로@0 2026-12-01T14:00 end 2026-12-06T23:59]"},
                {"이번주까지당근지원", "[이번주까지@0 2026-12-01T14:00 end 2026-12-06T23:59]"},
                {"이번달안에당근지원", "[이번달안에@0 2026-12-01T14:00 end 2026-12-31T23:59]"},
                {"다음주까지당근지원", "[다음주까지@0 2026-12-01T14:00 end 2026-12-13T23:59]"},
                {"이번주내내당근지원", "[이번주내내@0 2026-11-30T00:00 end 2026-12-06T23:59]"},
                {"다음주내로당근지원", "[다음주내로@0 2026-12-01T14:00 end 2026-12-13T23:59]"},
                {"이번주중으로당근지원", "[이번주중으로@0 2026-12-01T14:00 end 2026-12-06T23:59]"},
                {"지난주당근지원", "[지난주@0 2026-11-23T00:00]"}, {"담주당근지원", "[담주@0 2026-12-07T00:00]"},
                {"다다음주당근지원", "[다다음주@0 2026-12-14T00:00]"},
                {"요번주안에당근지원", "[요번주안에@0 2026-12-01T14:00 end 2026-12-06T23:59]"},
                {"이달안에당근지원", "[이달안에@0 2026-12-01T14:00 end 2026-12-31T23:59]"}}) {
            assertEquals(c[1], shown(c[0]), c[0]);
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

    @Test @DisplayName("요번은 이번과, 이달과 이 달은 이번 달과 같다 (월요일, 일요일 시작)") void sameAsIbeon() {
        for (WeekStart weekStart : WeekStart.values()) {
            for (String text : List.of("요번주안에 당근 지원", "요번 주 안에 자소서", "요번 주까지 자소서", "요번  주 안에 자소서",
                    "요번 달 안에 자소서", "요번달 안에 자소서", "요번주", "요번 주말까지", "요번 주 금요일 3시 회의", "요번 달 중순",
                    "이달 안에 보고서", "이달안에 보고서", "이 달 안에 보고서", "이달 내로 보고서", "이달 이내", "이달 안으로", "이달 중",
                    "이달 중에", "이달 초", "이달 중순", "이달까지", "이달 말까지", "이달말까지", "이 달 말까지", "이달 말 정산", "이달은 쉬기")) {
                String ibeon = text.replace("요번", "이번").replace("이 달", "이번 달").replace("이달", "이번 달");
                List<Object> got = read(text, TUE, weekStart);
                assertNotEquals(List.of(), got, text);
                assertEquals(read(ibeon, TUE, weekStart).subList(1, 4), got.subList(1, 4), text);
            }
        }
    }

    private static List<Object> until(String text, ZonedDateTime ref, WeekStart weekStart) {
        List<Object> r = read(text, ref, weekStart);
        return r.isEmpty() ? r : Arrays.asList(r.get(0), r.get(2));
    }

    @Test @DisplayName("이슈 #47의 재현 1~4") void issue() {
        ZonedDateTime monthEnd = at(2026, 12, 31, 23, 59);
        assertEquals(Arrays.asList("요번주안에", at(2026, 12, 6, 23, 59)), until("요번주안에 당근 지원", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("요번주안에", at(2026, 12, 5, 23, 59)), until("요번주안에 당근 지원", TUE, WeekStart.SUNDAY));
        assertEquals(Arrays.asList("요번 달 안에", monthEnd), until("요번 달 안에 자소서", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("이달 안에", monthEnd), until("이달 안에 보고서", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("이 달 안에", monthEnd), until("이 달 안에 보고서", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("이달까지", monthEnd), until("이달까지", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("이달 말까지", monthEnd), until("이달 말까지", TUE, WeekStart.MONDAY));
        assertEquals(at(2026, 12, 1, 0, 0), read("이달 초", TUE, WeekStart.MONDAY).get(1));
        assertEquals(at(2026, 12, 15, 0, 0), read("이달 중순", TUE, WeekStart.MONDAY).get(1));
        assertEquals(Arrays.asList("요번  주", at(2026, 11, 30, 0, 0)), read("요번  주", TUE, WeekStart.MONDAY).subList(0, 2));
        assertEquals(at(2026, 11, 29, 0, 0), read("요번  주", TUE, WeekStart.SUNDAY).get(1));
    }

    @Test @DisplayName("요번과 이달이 낱말 속이거나 뒤에 주, 달이 없으면 읽지 않는다") void notDates() {
        for (String text : List.of("요번 달력 정리", "이달의 일기", "이 달력 사기", "이 달걀 삶기", "요번 주문 확인", "요번 주소 변경",
                "요번 주제 발표", "요번 주인공 오디션", "요번 달리기 대회", "요번에 할 일", "요번 주의 일기", "이달리아 여행", "같이 달 보러 가자",
                "이 달팽이 키우기", "이 달콤한 디저트", "이 달고나 만들기", "이 달라진 점 정리", "이 달러 환전", "이 달빛 사진", "이 달성 목표",
                "이 달님 그리기", "이 달맞이 행사", "이 달리는 기차", "이 달인 되기", "요번 달팽이 관찰", "이달여행")) {
            assertEquals(List.of(), texts(text), text);
        }
    }

    @Test @DisplayName("수로 센 달과 주는 그대로") void counted() {
        assertEquals(Arrays.asList("두 달 안에", at(2027, 2, 1, 23, 59)), until("두 달 안에", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("2달 안에", at(2027, 2, 1, 23, 59)), until("2달 안에", TUE, WeekStart.MONDAY));
        assertEquals(Arrays.asList("이주 안에", at(2026, 12, 15, 23, 59)), until("이주 안에", TUE, WeekStart.MONDAY));
    }

    @Test @DisplayName("planning-pet-app T-PARSE-25, 26의 글") void planningPetApp() {
        for (String text : List.of("요번주안에 당근 지원", "요번 주 안에 자소서", "요번 주까지 자소서", "요번달 안에 자소서", "이달 안에 보고서",
                "이달 내로 보고서", "이달 말까지 보고서", "이달까지 보고서", "이 달 안에 보고서")) {
            ParsedEvent e = KoChrono.parseEvent(text, ParseOptions.defaults().withReferenceDate(SAT));
            String title = text.contains("당근") ? "당근 지원" : text.substring(text.lastIndexOf(' ') + 1);
            ZonedDateTime due = text.contains("주") ? at(2026, 11, 15, 23, 59) : at(2026, 11, 30, 23, 59);
            assertEquals(List.of(due, title), Arrays.asList(e.end(), e.title()), text);
        }
        for (String text : List.of("이달의 일기", "요번에 할 일", "요번 달력 정리")) {
            assertEquals(List.of(), all(text, SAT, WeekStart.MONDAY), text);
        }
    }

    @Test @DisplayName("SPEC.md 표의 예 (기준 2026-10-30)") void specRows() {
        ZonedDateTime monthEnd = at(2026, 10, 31, 23, 59);
        assertEquals(at(2026, 11, 1, 23, 59), read("요번주 안에", FRI, WeekStart.MONDAY).get(2));
        assertEquals(at(2026, 10, 30, 0, 0), read("요번 주 금요일", FRI, WeekStart.MONDAY).get(1));
        assertEquals(at(2026, 10, 31, 0, 0), read("요번달 말", FRI, WeekStart.MONDAY).get(1));
        assertEquals(monthEnd, read("이달 안에", FRI, WeekStart.MONDAY).get(2));
        assertEquals(monthEnd, read("이 달 말까지", FRI, WeekStart.MONDAY).get(2));
        assertEquals(at(2026, 10, 1, 0, 0), read("이달 초", FRI, WeekStart.MONDAY).get(1));
        assertEquals(at(2026, 10, 15, 0, 0), read("이달 중순", FRI, WeekStart.MONDAY).get(1));
        assertEquals(at(2026, 12, 30, 23, 59), read("두 달 안에", FRI, WeekStart.MONDAY).get(2));
        assertEquals(at(2026, 11, 13, 23, 59), read("이주 안에", FRI, WeekStart.MONDAY).get(2));
    }
}
