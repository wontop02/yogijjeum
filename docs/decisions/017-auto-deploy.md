# 017. main에 머지하면 자동으로 배포한다

- 날짜: 2026-12-03
- 상태: 결정

## 대안

- 손으로 `fly deploy`

## 이유

잊지 않고 늘 같은 방식으로 배포된다. 프론트는 Cloudflare Pages가, 백엔드는 GitHub Actions가 테스트 후 Fly.io에 올린다(`backend/` 가 바뀐 머지만).
