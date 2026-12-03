package com.yogijjeum.puzzle;

import java.math.BigInteger;
import java.util.function.IntUnaryOperator;

/**
 * 날 순번으로 정답 순번을 고른다: (순번 × step + offset) mod 개수.
 * step 이 개수와 서로소면 개수만큼의 순번 동안 같은 답이 다시 나오지 않는다.
 */
public final class AnswerPicker {

    /** 동네 모드. 2026-12-03 정식 시작 때 offset 을 바꿔 시험 기간(12-02~12-03) 정답과 겹치지 않게 했다. */
    public static final long DONG_STEP = 1297;
    public static final long DONG_OFFSET = 523;

    /** 세계 모드 1단계: 정답 나라를 고를 때. 나라 수와 서로소가 아니면 서로소가 될 때까지 늘려 쓴다. */
    public static final long COUNTRY_STEP = 7;
    public static final long COUNTRY_OFFSET = 11;

    /** 세계 모드 2단계: 그 나라 안에서 세부 지역을 고를 때. 마찬가지로 서로소가 되게 맞춘다. */
    public static final long DETAIL_STEP = 1297;
    public static final long DETAIL_OFFSET = 523;

    private AnswerPicker() {
    }

    public static int pick(long index, int count, long step, long offset) {
        if (count <= 0) {
            throw new IllegalArgumentException("개수는 1 이상이어야 합니다: " + count);
        }
        return (int) Math.floorMod(index * step + offset, (long) count);
    }

    /**
     * 세계 모드 정답. 나라 수만큼의 날을 한 바퀴로 보고, 한 바퀴 안에서는 나라가 한 번씩 나온다.
     * 세부 지역은 그 나라가 몇 번째 바퀴인지로 고른다.
     *
     * @return {나라 순번, 세부 지역 순번}
     */
    public static int[] pickWorld(long dayIndex, int countryCount, IntUnaryOperator detailCountOf) {
        int country = pick(Math.floorMod(dayIndex, (long) countryCount), countryCount,
                coprimeStep(COUNTRY_STEP, countryCount), COUNTRY_OFFSET);
        long round = Math.floorDiv(dayIndex, (long) countryCount);
        int detailCount = detailCountOf.applyAsInt(country);
        int detail = pick(round, detailCount, coprimeStep(DETAIL_STEP, detailCount), DETAIL_OFFSET);
        return new int[]{country, detail};
    }

    /** base 부터 1씩 늘려 count 와 서로소인 첫 값. base 가 이미 서로소면 base 그대로다. */
    public static long coprimeStep(long base, int count) {
        long step = base;
        while (!BigInteger.valueOf(step).gcd(BigInteger.valueOf(count)).equals(BigInteger.ONE)) {
            step++;
        }
        return step;
    }

    public static void requireCoprime(long step, int count) {
        if (!BigInteger.valueOf(step).gcd(BigInteger.valueOf(count)).equals(BigInteger.ONE)) {
            throw new IllegalStateException("step(" + step + ")이 개수(" + count + ")와 서로소가 아니라 정답이 겹칩니다.");
        }
    }
}
