package com.yogijjeum.puzzle.dto;

/**
 * 오늘 순위. 먼저 찾은 사람들과만 비교해서, 나중에 다시 물어도 바뀌지 않는다.
 *
 * @param rank   몇 등인지 (1부터). 공동이면 같은 등수
 * @param tied   먼저 찾은 사람 중 시도·가이드 횟수가 똑같은 사람이 있는지
 * @param solved 이 기록까지 찾은 사람 수 (자기 포함). 화면은 이 수가 적으면 등수, 많으면 상위 % 로 보여 준다
 */
public record RankResponse(long rank, boolean tied, long solved) {
}
