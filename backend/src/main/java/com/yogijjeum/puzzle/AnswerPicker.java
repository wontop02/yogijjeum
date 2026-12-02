package com.yogijjeum.puzzle;

/**
 * 날짜 순번으로 정답 동의 순번을 고른다.
 * (순번 × 1297 + 2011) mod 전체 개수. 1297 이 전체 개수와 서로소라서, 전체 개수만큼의 날 동안 같은 동이 다시 나오지 않는다.
 * 프로토타입(프론트) 공식과 같아서 지금까지 나간 정답과 이어진다.
 */
public final class AnswerPicker {

    static final long STEP = 1297;
    static final long OFFSET = 2011;

    private AnswerPicker() {
    }

    public static int pick(long dayIndex, int regionCount) {
        if (regionCount <= 0) {
            throw new IllegalArgumentException("동 개수는 1 이상이어야 합니다: " + regionCount);
        }
        return (int) Math.floorMod(dayIndex * STEP + OFFSET, (long) regionCount);
    }
}
