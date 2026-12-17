package com.yogijjeum.puzzle;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** 서버 비밀키로 순회별 순서를 정한다. DB에 확정된 칸은 고정하고 나머지만 채운다. */
public final class AnswerPicker {

    private static final String ALGORITHM = "HmacSHA256";
    private final SecretKeySpec key;

    public AnswerPicker(byte[] secret) {
        if (secret == null || secret.length < 32) {
            throw new IllegalArgumentException("정답 키는 32바이트 이상이어야 합니다.");
        }
        this.key = new SecretKeySpec(secret, ALGORITHM);
    }

    public String pick(String scope, long cycle, int position, List<String> candidates,
                       Map<Integer, String> fixedAnswers) {
        Set<String> available = new HashSet<>(candidates);
        if (candidates.isEmpty() || available.size() != candidates.size()
                || position < 0 || position >= candidates.size()) {
            throw new IllegalArgumentException("정답 후보와 순회 위치를 확인해 주세요.");
        }
        Set<String> fixed = new HashSet<>(fixedAnswers.values());
        if (fixed.size() != fixedAnswers.size() || !available.containsAll(fixed)
                || fixedAnswers.keySet().stream().anyMatch(i -> i < 0 || i >= candidates.size())) {
            throw new IllegalStateException("저장된 정답이 현재 순회 규칙과 맞지 않습니다.");
        }
        if (fixedAnswers.containsKey(position)) {
            return fixedAnswers.get(position);
        }
        Mac mac = newMac(); // Mac은 요청 사이에 공유하지 않는다.
        List<Ranked> remaining = new ArrayList<>();
        for (String code : candidates) {
            if (!fixed.contains(code)) {
                String input = "yogijjeum/answers/v1\0" + scope + "\0" + cycle + "\0" + code;
                remaining.add(new Ranked(code, mac.doFinal(input.getBytes(StandardCharsets.UTF_8))));
            }
        }
        remaining.sort((a, b) -> {
            int result = Arrays.compareUnsigned(a.rank(), b.rank());
            return result != 0 ? result : a.code().compareTo(b.code());
        });
        int next = 0;
        for (int slot = 0; slot <= position; slot++) {
            if (!fixedAnswers.containsKey(slot)) {
                if (slot == position) {
                    return remaining.get(next).code();
                }
                next++;
            }
        }
        throw new IllegalStateException("정답 순회 위치를 찾을 수 없습니다.");
    }

    private Mac newMac() {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("정답 순서를 생성할 수 없습니다.", e);
        }
    }

    private record Ranked(String code, byte[] rank) {
    }
}
