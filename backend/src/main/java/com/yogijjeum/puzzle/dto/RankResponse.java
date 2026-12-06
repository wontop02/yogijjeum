package com.yogijjeum.puzzle.dto;

/**
 * 지금 순위. 지금까지 찾은 모두와 비교한다(나중에 더 잘한 사람이 오면 내려간다).
 *
 * @param rank   몇 등인지 (1부터). 공동이면 같은 등수
 * @param tied   나 말고 시도·가이드 횟수가 똑같은 사람이 있는지
 * @param solved 오늘 지금까지 찾은 사람 수 (자기 포함). 화면은 이 수가 적으면 등수, 많으면 상위 % 로 보여 준다
 */
public record RankResponse(long rank, boolean tied, long solved) {
}
