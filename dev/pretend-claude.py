"""A pretend Claude for tests on the laptop. It is free, and it fails when you tell it to.

Start:   python3 dev/pretend-claude.py
Change:  curl localhost:9999/mode/busy

Modes:   ok          answers
         busy        always says "too busy"
         busy-twice  says "too busy" two times, then answers
         wrong-key   refuses the key
         silent      never answers
"""
import json
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MODES = ["ok", "busy", "busy-twice", "wrong-key", "silent"]
state = {"mode": "ok", "calls": 0}


class PretendClaude(BaseHTTPRequestHandler):

    def do_GET(self):
        mode = self.path.removeprefix("/mode/")
        if mode not in MODES:
            return self.reply(404, {"modes": MODES})
        state.update(mode=mode, calls=0)
        print(f"--- mode is now: {mode}", flush=True)
        self.reply(200, {"mode": mode})

    def do_POST(self):
        self.rfile.read(int(self.headers.get("Content-Length", 0)))
        state["calls"] += 1
        mode, number = state["mode"], state["calls"]
        if mode == "silent":
            print(f"call {number}: silent", flush=True)
            time.sleep(300)
        elif mode == "busy" or (mode == "busy-twice" and number <= 2):
            self.reply(529, {"type": "error", "error": {"type": "overloaded_error"}}, number)
        elif mode == "wrong-key":
            self.reply(401, {"type": "error", "error": {"type": "authentication_error"}}, number)
        else:
            self.reply(200, {
                "model": "pretend-claude",
                "content": [{"type": "text", "text": f"Pretend summary number {number}."}],
                "stop_reason": "end_turn",
                "usage": {"input_tokens": 0, "output_tokens": 0}}, number)

    def reply(self, status, body, number=None):
        if number:
            print(f"call {number}: answered with {status}", flush=True)
        data = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *args):
        pass  # our own short lines are enough


print("Pretend Claude is listening on port 9999, mode: ok", flush=True)
ThreadingHTTPServer(("localhost", 9999), PretendClaude).serve_forever()
