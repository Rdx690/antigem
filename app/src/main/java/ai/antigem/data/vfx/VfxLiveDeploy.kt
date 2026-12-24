package ai.antigem.data.vfx

import java.io.File

/**
 * Termux Live deploy kit for a generated project.
 *
 * One tap in the Studio writes a zero-dependency Python live server plus Termux start/stop/domain
 * scripts into the project folder, then (in the app) starts the server as a background Run.
 * The server keeps running while the app process lives — with mobile data OFF it stays reachable
 * from this phone's browser and from any device on the same Wi-Fi/hotspot (auto-generated LAN link
 * with the project slug). A PUBLIC auto-domain (Cloudflare quick tunnel / localhost.run) needs the
 * internet on — that is what live-domain.sh is for, in Termux.
 */
object VfxLiveDeploy {

    data class LivePlan(val folder: File, val command: String, val slug: String)

    fun slugOf(folder: File): String =
        folder.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "site" }

    private fun safeTitle(title: String): String =
        title.replace("\"", "").replace("'", "").replace("\n", " ").take(50).ifBlank { "Meri Site" }

    private fun fill(template: String, title: String, slug: String): String =
        template.replace("%%TITLE%%", title).replace("%%SLUG%%", slug).replace("%%D%%", "$")

    /** True when this main file can be served live: an HTML page or a Node server entry. */
    fun isLiveServable(mainFile: File): Boolean =
        mainFile.extension.lowercase() in setOf("html", "htm") || mainFile.name == "server.js"

    fun prepare(mainFile: File, title: String): LivePlan {
        val folder = mainFile.parentFile ?: mainFile.absoluteFile.parentFile
        val slug = slugOf(folder)
        val safe = safeTitle(title)
        File(folder, "live_server.py").writeText(fill(LIVE_SERVER, safe, slug))
        File(folder, "start-live.sh").writeText(fill(START_LIVE, safe, slug))
        File(folder, "stop-live.sh").writeText(fill(STOP_LIVE, safe, slug))
        File(folder, "live-domain.sh").writeText(fill(LIVE_DOMAIN, safe, slug))
        File(folder, "DEPLOY_TERMUX.txt").writeText(deployGuide(folder, safe, slug))
        val command = if (mainFile.name == "server.js") {
            "node server.js"
        } else {
            "while true; do python3 live_server.py; sleep 2; done"
        }
        return LivePlan(folder, command, slug)
    }

    private fun deployGuide(folder: File, title: String, slug: String): String = buildString {
        appendLine("# " + title + " — Termux Live deploy")
        appendLine()
        appendLine("YE FOLDER: " + folder.absolutePath)
        appendLine()
        appendLine("## 2 raste hain")
        appendLine("A) AntiGem app se: Studio me result pe 'Termux Live' button dabao — server app ke")
        appendLine("   Run panel me background me chalega, panel/link wahi dikhega. App band karke bhi")
        appendLine("   jab tak app ki service zinda hai, server active rahega.")
        appendLine("B) Termux app se: Termux kholo, folder me jao, script chalao:")
        appendLine("   cd " + folder.absolutePath)
        appendLine("   bash start-live.sh")
        appendLine("   (Pehli baar Termux me shared storage na dikhe to: termux-setup-storage, phir Allow)")
        appendLine()
        appendLine("## Links (auto-generated)")
        appendLine("- Is phone ke browser me:  http://127.0.0.1:8080/" + slug + "/")
        appendLine("- Hotspot / ek hi Wi-Fi pe dusre phone se: start-live.sh ke output wala")
        appendLine("  http://<phone-ka-IP>:8080/" + slug + "/ wala link — MOBILE DATA OFF hone pe bhi")
        appendLine("  chalega, kyunki ye tumhare phone ke andar ka network hai.")
        appendLine("- Asli PUBLIC domain (pure internet se) sirf data/internet ON pe banta hai:")
        appendLine("  bash live-domain.sh  ->  random trycloudflare.com / lhr.life domain milega.")
        appendLine()
        appendLine("## Band karne ke liye")
        appendLine("   bash stop-live.sh      (Termux)")
        appendLine("   ya AntiGem Run panel me Stop button.")
        appendLine()
        appendLine("Note: dusra phone hotspot/Wi-Fi se connected hona chahiye; door baithe logon ke")
        appendLine("liye public domain (live-domain.sh) use karo — uske liye internet ON rakho.")
    }

    // ================================================================== templates

    private const val LIVE_SERVER = """
# %%TITLE%% — Live server (AntiGem / Termux) — python3 live_server.py
# Folder ki HTML files ko live dikhata hai. Mobile data OFF ho tab bhi hotspot/WiFi
# pe dusre phone iske link se khol sakte hain (phone ke andar ka network).
import os
import socket
import sys
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer

SLUG = '%%SLUG%%'
ROOT = os.path.dirname(os.path.abspath(__file__))


def lan_ips():
    ips = []
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(('8.8.8.8', 80))
        ip = s.getsockname()[0]
        s.close()
        if not ip.startswith('127.'):
            ips.append(ip)
    except OSError:
        pass
    try:
        for info in socket.getaddrinfo(socket.gethostname(), None):
            ip = info[4][0]
            if ':' not in ip and not ip.startswith('127.') and ip not in ips:
                ips.append(ip)
    except OSError:
        pass
    return ips


def main_file():
    if os.path.exists(os.path.join(ROOT, 'index.html')):
        return 'index.html'
    htmls = sorted(f for f in os.listdir(ROOT) if f.lower().endswith(('.html', '.htm')))
    return htmls[0] if htmls else None


class Handler(SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        SimpleHTTPRequestHandler.__init__(self, *args, directory=ROOT, **kwargs)

    def log_message(self, fmt, *args):
        try:
            sys.stderr.write('[live] ' + (fmt % args) + '\n')
        except Exception:
            pass

    def end_headers(self):
        self.send_header('Cache-Control', 'no-store')
        self.send_header('Access-Control-Allow-Origin', '*')
        SimpleHTTPRequestHandler.end_headers(self)

    def do_GET(self):
        path = self.path.split('?')[0].split('#')[0]
        main = main_file()
        if path in ('/' + SLUG, '/' + SLUG + '/') and main:
            self.path = '/' + main
        elif path == '/' and not os.path.exists(os.path.join(ROOT, 'index.html')):
            files = sorted(f for f in os.listdir(ROOT) if f.lower().endswith(('.html', '.htm')))
            if files:
                self.send_response(200)
                self.send_header('Content-type', 'text/html; charset=utf-8')
                self.end_headers()
                body = '<h1>' + SLUG + '</h1><ul>'
                for f in files:
                    body += '<li><a href="/' + f + '">' + f + '</a></li>'
                body += '</ul>'
                self.wfile.write(body.encode('utf-8'))
                return
        SimpleHTTPRequestHandler.do_GET(self)


def free_port():
    want = int(os.environ.get('PORT', '0') or '0')
    candidates = [want] if want else list(range(8080, 8100))
    for p in candidates:
        s = socket.socket()
        try:
            s.bind(('0.0.0.0', p))
            s.close()
            return p
        except OSError:
            continue
    raise SystemExit('Koi free port nahi mila (8080-8099 sab busy hain)')


def main():
    port = free_port()
    links = ['http://127.0.0.1:' + str(port) + '/' + SLUG + '/']
    for ip in lan_ips():
        links.append('http://' + ip + ':' + str(port) + '/' + SLUG + '/')
    with open(os.path.join(ROOT, 'live.port'), 'w') as f:
        f.write(str(port))
    with open(os.path.join(ROOT, 'LIVE_LINK.txt'), 'w', encoding='utf-8') as f:
        f.write('%%TITLE%% — LIVE links (data OFF bhi chalega, same WiFi/hotspot pe)\n')
        for link in links:
            f.write(link + '\n')
        f.write('Is phone pe: http://127.0.0.1:' + str(port) + '/\n')
    print('==========================================')
    print(' LIVE: %%TITLE%%')
    for link in links:
        print('  ' + link)
    print(' Band: Termux me bash stop-live.sh, app me Run panel Stop')
    print('==========================================', flush=True)
    server = ThreadingHTTPServer(('0.0.0.0', port), Handler)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print('Live band ho gaya. Bye!')


main()
"""

    private const val START_LIVE = """
#!/usr/bin/env bash
# %%TITLE%% — Termux Live start. Server background me chalega;
# Termux band karne pe bhi active rahega (wake-lock on ho jata hai).
cd "%%D%%(dirname "%%D%%0")" || exit 1
command -v termux-wake-lock >/dev/null 2>&1 && termux-wake-lock
if [ -f live.pid ]; then
  kill "%%D%%(cat live.pid)" 2>/dev/null
  sleep 1
fi
nohup bash -c 'while true; do python3 live_server.py; sleep 2; done' > live.log 2>&1 &
echo %%D%%! > live.pid
sleep 2
echo "--- LIVE chal gaya ---"
cat live.log
echo "Upar wale link ko is phone ya hotspot/WiFi se kholo (data OFF bhi chalega)."
echo "Band karne ke liye:  bash stop-live.sh"
"""

    private const val STOP_LIVE = """
#!/usr/bin/env bash
# Live server band karo.
cd "%%D%%(dirname "%%D%%0")" || exit 1
if [ -f live.pid ]; then
  kill "%%D%%(cat live.pid)" 2>/dev/null
  rm -f live.pid
fi
command -v pkill >/dev/null 2>&1 && pkill -f live_server.py 2>/dev/null
command -v termux-wake-unlock >/dev/null 2>&1 && termux-wake-unlock
echo "Live band ho gaya."
"""

    private const val LIVE_DOMAIN = """
#!/usr/bin/env bash
# Auto PUBLIC domain — iske liye internet (mobile data / WiFi) ON hona chahiye.
# Random domain milega: trycloudflare.com (cloudflared) ya lhr.life (localhost.run).
cd "%%D%%(dirname "%%D%%0")" || exit 1
PORT=8080
[ -f live.port ] && PORT="%%D%%(cat live.port)"
echo "Public domain bana raha hoon (localhost port %%D%%PORT)..."
if command -v cloudflared >/dev/null 2>&1; then
  cloudflared tunnel --url "http://127.0.0.1:%%D%%PORT"
elif command -v ssh >/dev/null 2>&1; then
  ssh -o StrictHostKeyChecking=no -o ServerAliveInterval=30 -R 80:127.0.0.1:%%D%%PORT localhost.run
else
  echo "Pehle ek baar install karo:  pkg install -y cloudflared openssh"
  echo "Phir dobara chalao:  bash live-domain.sh"
fi
"""
}
