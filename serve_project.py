#!/usr/bin/env python3
# -*- coding: utf-8 -*-

import argparse
import json
import os
import socketserver
import subprocess
import sys
import threading
import time
import urllib.request
import http.server

# ---------------- HTTP handler: só servir arquivos/dirs da raiz ----------------
def make_handler(root_dir: str):
    class RootHandler(http.server.SimpleHTTPRequestHandler):
        def __init__(self, *args, **kwargs):
            # directory controla a raiz servida
            super().__init__(*args, directory=root_dir, **kwargs)

        # cabeçalhos úteis
        def end_headers(self):
            self.send_header("Cache-Control", "no-store")
            self.send_header("X-Content-Type-Options", "nosniff")
            super().end_headers()

        def log_message(self, fmt, *args):
            sys.stdout.write("[%s] %s\n" % (self.address_string(), fmt % args))

    return RootHandler

# ---------------- HTTP server ----------------
def start_http_server(root_dir: str, port: int):
    class QuietTCPServer(socketserver.TCPServer):
        allow_reuse_address = True

    Handler = make_handler(root_dir)
    httpd = QuietTCPServer(("", port), Handler)

    t = threading.Thread(target=httpd.serve_forever, kwargs={"poll_interval": 0.5}, daemon=True)
    t.start()
    return httpd

# ---------------- ngrok ----------------
def start_ngrok(port: int, ngrok_bin: str):
    try:
        proc = subprocess.Popen(
            [ngrok_bin, "http", str(port)],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            stdin=subprocess.DEVNULL,
            start_new_session=True,
        )
    except FileNotFoundError:
        print("[ngrok] binário não encontrado. Continuando sem túnel público.")
        return None, None

    public_urls = None
    for _ in range(60):
        time.sleep(1.0)
        try:
            with urllib.request.urlopen("http://127.0.0.1:4040/api/tunnels", timeout=1.5) as r:
                data = json.loads(r.read().decode("utf-8"))
                urls = [t.get("public_url") for t in data.get("tunnels", []) if isinstance(t.get("public_url"), str)]
                if urls:
                    public_urls = urls
                    break
        except Exception:
            continue
    if not public_urls:
        print("[ngrok] Não foi possível obter URL pública. Verifique se o authtoken está configurado.")
    return proc, public_urls

def kill_process_tree(proc: subprocess.Popen):
    if not proc:
        return
    try:
        if sys.platform.startswith("win"):
            subprocess.run(["taskkill", "/F", "/T", "/PID", str(proc.pid)], check=False)
        else:
            os.killpg(os.getpgid(proc.pid), 15)
    except Exception:
        proc.terminate()
    finally:
        try:
            proc.wait(timeout=5)
        except Exception:
            pass

# ---------------- main ----------------
def main():
    ap = argparse.ArgumentParser(description="Serve TODOS os arquivos/dirs da raiz do projeto via HTTP + ngrok.")
    ap.add_argument("--dir", default=".", help="Diretório raiz a servir (default: .)")
    ap.add_argument("--port", type=int, default=8000, help="Porta HTTP local (default: 8000)")
    ap.add_argument("--ngrok", default="ngrok", help="Caminho do binário do ngrok (default: ngrok no PATH)")
    args = ap.parse_args()

    root_dir = os.path.abspath(args.dir)
    print(f"[init] Servindo a raiz: {root_dir}")
    print(f"[http] Local: http://127.0.0.1:{args.port}/  (listagem de diretórios ativa)")

    httpd = start_http_server(root_dir, args.port)

    print("[ngrok] Tentando abrir túnel...")
    ngrok_proc, urls = start_ngrok(args.port, args.ngrok)
    if urls:
        print("[ngrok] URLs públicas:")
        for u in urls:
            print(" ", u)
            # exemplos de caminhos diretos:
            print("   Ex.:", u + "/app/src/main/AndroidManifest.xml")
            print("   Ex.:", u + "/gradle/wrapper/gradle-wrapper.properties")
    else:
        print("[ngrok] Sem URL pública. Verifique ngrok/authtoken e tente novamente.")

    try:
        while True:
            time.sleep(60)
    except KeyboardInterrupt:
        print("\n[stop] Encerrando...")
    finally:
        if ngrok_proc:
            print("[ngrok] Matando túnel...")
            kill_process_tree(ngrok_proc)
        try:
            httpd.shutdown()
        except Exception:
            pass

if __name__ == "__main__":
    main()
