// 매시 7분에 GitHub Actions 의 백엔드 검사 워크플로를 실행시킨다(workflow_dispatch).
// 실행을 못 시키면(토큰 만료 등) 디스코드로 알린다. 감시가 조용히 멈추지 않게 하려는 것이다.
//
// 비밀값
//   GH_DISPATCH_TOKEN    이 저장소만, Actions 읽기·쓰기 권한만 있는 GitHub 토큰 (fine-grained)
//   DISCORD_WEBHOOK_URL  실행을 못 시켰을 때 알릴 디스코드 웹후크 (없으면 로그만 남긴다)
export default {
  async scheduled(_controller, env, ctx) {
    ctx.waitUntil(dispatch(env));
  },
};

async function dispatch(env) {
  const url = `https://api.github.com/repos/${env.REPO}/actions/workflows/${env.WORKFLOW}/dispatches`;
  let problem;
  try {
    const res = await fetch(url, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${env.GH_DISPATCH_TOKEN}`,
        Accept: 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28',
        'User-Agent': 'yogijjeum-check-cron',
      },
      body: JSON.stringify({ ref: 'main' }),
    });
    if (res.status === 204) {
      console.log('검사 워크플로 실행시킴');
      return;
    }
    problem = `GitHub 응답 ${res.status}: ${(await res.text()).slice(0, 200)}`;
  } catch (e) {
    problem = `GitHub 호출 실패: ${e}`;
  }
  console.error(problem);
  if (!env.DISCORD_WEBHOOK_URL) return;
  await fetch(env.DISCORD_WEBHOOK_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      content: `🚨 **요기쯤 매시 백엔드 검사를 실행하지 못했어요** (Cloudflare Worker yogijjeum-check-cron)\n- ${problem}\n토큰이 만료됐으면 새로 만들어 \`npx wrangler secret put GH_DISPATCH_TOKEN\` 으로 넣어 주세요 (docs/deploy.md).`,
    }),
  });
}
