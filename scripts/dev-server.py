"""로컬 개발용 정적 서버. frontend/ 를 띄우고, Cloudflare Pages 처럼 /world 도 index.html 을 보여 준다.
사용: python3 scripts/dev-server.py [포트]   (기본 5173)
"""
import http.server
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'frontend')
PAGES = {'/world'}  # frontend/_redirects 와 맞춘다


class Handler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=ROOT, **kwargs)

    def do_GET(self):
        if self.path.split('?', 1)[0] == '/world/':  # 끝 / 는 없는 주소로 옮긴다 (_redirects 와 같게)
            self.send_response(301)
            self.send_header('Location', '/world')
            self.end_headers()
            return
        super().do_GET()

    def translate_path(self, path):
        if path.split('?', 1)[0].split('#', 1)[0] in PAGES:
            path = '/index.html'
        return super().translate_path(path)

    def end_headers(self):
        self.send_header('Cache-Control', 'no-store')  # 고친 파일이 바로 보이게
        super().end_headers()


if __name__ == '__main__':
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 5173
    print(f'http://localhost:{port}  (세계 모드: /world)')
    http.server.ThreadingHTTPServer(('', port), Handler).serve_forever()
