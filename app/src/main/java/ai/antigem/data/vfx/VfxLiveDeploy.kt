package ai.antigem.data.vfx

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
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

    // ------------------------------------------------ Always Online (saved deployments)

    data class AlwaysDeployment(val folderPath: String, val command: String, val name: String)

    private const val LIVE_PREFS = "vfx_live_prefs"
    private const val KEY_ALWAYS = "always_online"

    fun alwaysOnlineList(context: Context): List<AlwaysDeployment> {
        val raw = context.getSharedPreferences(LIVE_PREFS, Context.MODE_PRIVATE).getString(KEY_ALWAYS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AlwaysDeployment(o.optString("folder"), o.optString("command"), o.optString("name"))
            }
        }.getOrDefault(emptyList())
    }

    fun isAlwaysOnline(context: Context, folderPath: String): Boolean =
        alwaysOnlineList(context).any { it.folderPath == folderPath }

    fun setAlwaysOnline(context: Context, folderPath: String, command: String, name: String, on: Boolean) {
        val list = alwaysOnlineList(context).filter { it.folderPath != folderPath }.toMutableList()
        if (on) list += AlwaysDeployment(folderPath, command, name)
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("folder", it.folderPath).put("command", it.command).put("name", it.name))
        }
        context.getSharedPreferences(LIVE_PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ALWAYS, arr.toString()).apply()
    }

    fun prepare(mainFile: File, title: String): LivePlan {
        val folder = mainFile.parentFile ?: mainFile.absoluteFile.parentFile
        val slug = slugOf(folder)
        val safe = safeTitle(title)
        File(folder, "live_server.py").writeText(fill(LIVE_SERVER, safe, slug))
        File(folder, "start-live.sh").writeText(fill(START_LIVE, safe, slug))
        File(folder, "stop-live.sh").writeText(fill(STOP_LIVE, safe, slug))
        File(folder, "live-domain.sh").writeText(fill(LIVE_DOMAIN, safe, slug))
        File(folder, "deploy-cloud.sh").writeText(fill(CLOUD_DEPLOY, safe, slug))
        File(folder, "deploy-github.sh").writeText(fill(GITHUB_DEPLOY, safe, slug))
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
        appendLine("  bash live-domain.sh  ->  random domain milega (cloudflared / ngrok /")
        appendLine("  localhost.run / serveo auto-try hote hain; ngrok ke liye free token config karo;")
        appendLine("  restart karta hai — domain hamesha chalu rehta hai jab tak internet ON hai.")
        appendLine("  Ek saath local + public:  PUBLIC=1 bash start-live.sh")
        appendLine()
        appendLine("## HAMESHA ONLINE — phone band ho tab bhi chalega (Cloud deploy)")
        appendLine("Phone band ya network off ho to phone wala server online nahi reh sakta.")
        appendLine("Lekin Cloudflare Pages pe daal do to site 24x7 online rahegi:")
        appendLine("   bash deploy-cloud.sh   (Termux me; pehli baar free Cloudflare login manga jayega)")
        appendLine("   Phir https://<slug>.pages.dev wala link hamesha chalega, phone off pe bhi.")
        appendLine()
        appendLine("## GitHub Pages (free hamesha-online domain, Termux se)")
        appendLine("   bash deploy-github.sh   — gh CLI se repo banega + Pages on hoga;")
        appendLine("   site https://<username>.github.io/<slug>/ par 24x7 online rahegi.")
        appendLine("   App se ek tap: My Domains me us project ka 'GitHub Pages' button.")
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
if [ "%%D%%{PUBLIC:-0}" = "1" ]; then
  nohup bash live-domain.sh > domain.log 2>&1 &
  echo %%D%%! > domain.pid
  echo "Public domain bhi ON hai — domain.log me random domain link dikhega."
fi
if command -v termux-wake-lock >/dev/null 2>&1; then
  mkdir -p "%%D%%HOME/.termux/boot" 2>/dev/null
  BOOT_FILE="%%D%%HOME/.termux/boot/vfx-live"
  printf '%s\n' '#!/data/data/com.termux/files/usr/bin/bash' > "%%D%%BOOT_FILE"
  printf 'for i in 1 2 3 4 5 6 7 8 9 10 11 12; do [ -d "%s" ] && break; sleep 5; done\n' "%%D%%PWD" >> "%%D%%BOOT_FILE"
  printf 'cd "%s" && bash start-live.sh\n' "%%D%%PWD" >> "%%D%%BOOT_FILE"
  chmod +x "%%D%%BOOT_FILE"
  echo "Always-Online ON: phone reboot ke baad Termux:Boot is project ko auto-start karega."
fi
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
if [ -f domain.pid ]; then
  kill "%%D%%(cat domain.pid)" 2>/dev/null
  rm -f domain.pid
fi
command -v pkill >/dev/null 2>&1 && pkill -f live_server.py 2>/dev/null
command -v pkill >/dev/null 2>&1 && pkill -f live-domain.sh 2>/dev/null
command -v pkill >/dev/null 2>&1 && pkill -f cloudflared 2>/dev/null
command -v pkill >/dev/null 2>&1 && pkill -f localhost.run 2>/dev/null
command -v pkill >/dev/null 2>&1 && pkill -f serveo.net 2>/dev/null
command -v termux-wake-unlock >/dev/null 2>&1 && termux-wake-unlock
echo "Live band ho gaya."
"""

    private const val CLOUD_DEPLOY = """
#!/usr/bin/env bash
# %%TITLE%% — Cloudflare Pages deploy: phone band ho ya network off,
# site phir bhi 24x7 ONLINE rahegi (free Cloudflare hosting).
cd "%%D%%(dirname "%%D%%0")" || exit 1
command -v wrangler >/dev/null 2>&1 || npm install -g wrangler
echo "Pehli baar browser se FREE Cloudflare login manga jayega, phir deploy hoga..."
wrangler pages deploy . --project-name "%%SLUG%%"
echo "Upar mila https://%%SLUG%%.pages.dev link = hamesha online domain."
echo "Tip: My Domains me Edit karke ye public URL save kar do."
"""

    private const val GITHUB_DEPLOY = """
#!/usr/bin/env bash
# %%TITLE%% — GitHub Pages deploy: free hamesha-online domain (phone off pe bhi).
cd "%%D%%(dirname "%%D%%0")" || exit 1
command -v gh >/dev/null 2>&1 || pkg install -y gh
gh auth status >/dev/null 2>&1 || gh auth login
REPO="%%SLUG%%"
if [ ! -d .git ]; then
  git init -b main
  git add -A
  git commit -m "Deploy site"
fi
gh repo view "%%D%%REPO" >/dev/null 2>&1 || gh repo create "%%D%%REPO" --public --source=. --remote=origin --push
git push origin HEAD:main 2>/dev/null || true
gh api -X POST "repos/{owner}/%%D%%REPO/pages" -f "source[branch]=main" >/dev/null 2>&1 || true
echo "Site live hogi (2-3 minute): https://%%D%%(gh api user -q .login).github.io/%%D%%REPO/"
echo "My Domains me Edit karke ye URL save kar dena."
"""

    private const val LIVE_DOMAIN = """
#!/usr/bin/env bash
# Public LIVE domain supervisor — hamesha chalu rakho.
# Internet ON hone pe ek auto random public domain banegi; tunnel girne pe
# khud restart hoga. Free raste try hote hain: cloudflared, phir ngrok
# (free token config ho to), phir localhost.run / serveo (ssh) baari-baari.
cd "%%D%%(dirname "%%D%%0")" || exit 1
trap 'echo "Public domain band ho gaya."; exit 0' INT TERM
PORT=8080
[ -f live.port ] && PORT="%%D%%(cat live.port)"
TRY=0
echo "Public domain supervisor shuru (local port %%D%%PORT) — band karne ke liye Ctrl+C"
while true; do
  if command -v curl >/dev/null 2>&1; then
    if ! curl -s --max-time 3 -o /dev/null "http://127.0.0.1:%%D%%PORT/"; then
      echo "Local server port %%D%%PORT pe nahi mila — pehle bash start-live.sh chalao. 10 sec me dobara check..."
      sleep 10
      [ -f live.port ] && PORT="%%D%%(cat live.port)"
      continue
    fi
  fi
  if command -v cloudflared >/dev/null 2>&1; then
    echo ">> Cloudflare public domain bana raha hoon (link neeche aayega)..."
    cloudflared tunnel --url "http://127.0.0.1:%%D%%PORT"
  elif command -v ngrok >/dev/null 2>&1 && { [ -n "%%D%%{NGROK_AUTHTOKEN:-}" ] || [ -f "%%D%%HOME/.config/ngrok/ngrok.yml" ]; }; then
    echo ">> ngrok public domain bana raha hoon (link neeche aayega)..."
    ngrok http %%D%%PORT
  elif command -v ssh >/dev/null 2>&1; then
    TRY=%%D%%(( %%D%%TRY + 1 ))
    if [ %%D%%(( %%D%%TRY % 2 )) -eq 1 ]; then
      echo ">> localhost.run public domain bana raha hoon (link neeche aayega)..."
      ssh -o StrictHostKeyChecking=no -o ServerAliveInterval=30 -R 80:127.0.0.1:%%D%%PORT localhost.run
    else
      echo ">> serveo public domain bana raha hoon (link neeche aayega)..."
      ssh -o StrictHostKeyChecking=no -o ServerAliveInterval=30 -R 80:localhost:%%D%%PORT serveo.net
    fi
  else
    echo "Pehle ek baar install karo:  pkg install -y cloudflared openssh  (10 sec me dobara check hoga)"
    echo "ngrok ke liye: ngrok.com se free account bana ke  ngrok config add-authtoken <TOKEN>  chalao, phir ngrok bhi auto-try hoga." 
    sleep 10
    continue
  fi
  echo "Tunnel band hua — 5 sec me dobara shuru karta hoon (hamesha chalu rakhna hai)..."
  sleep 5
done
"""
}
