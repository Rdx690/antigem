package ai.antigem.data.vfx

import android.content.Context
import ai.antigem.data.run.RunEntry
import ai.antigem.data.run.RunManager
import ai.antigem.data.run.RunStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.NetworkInterface
import java.util.UUID

/**
 * My VPS: a persistent Ubuntu-style virtual server that lives inside the app.
 * Services (web server / arbitrary command) run as background runs via RunManager,
 * so they keep going while the panel is closed, with the app's wake lock held.
 * Auto-start services are mirrored into the Always Online list, so VfxBootReceiver
 * restarts them after a reboot. Honest limit: this VPS runs on the phone, so it
 * needs the phone on; for 24x7 with the phone off, deploy the web service to
 * GitHub Pages (deployGithub) or use writeSetupScript on a real Ubuntu/Debian VPS.
 */
object VfxVps {

    data class VpsService(
        val id: String,
        val name: String,
        val kind: String, // "web" or "command"
        val command: String,
        val folderPath: String,
        val port: Int,
        val autoStart: Boolean
    )

    private const val PREFS = "vfx_vps_prefs"
    private const val KEY = "services"

    fun root(context: Context): File = File(context.filesDir, "vps").apply { mkdirs() }

    fun services(context: Context): List<VpsService> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                VpsService(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    kind = o.optString("kind", "command"),
                    command = o.optString("command"),
                    folderPath = o.optString("folder"),
                    port = o.optInt("port", 0),
                    autoStart = o.optBoolean("auto")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(context: Context, list: List<VpsService>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id).put("name", s.name).put("kind", s.kind)
                    .put("command", s.command).put("folder", s.folderPath)
                    .put("port", s.port).put("auto", s.autoStart)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, arr.toString()).apply()
    }

    fun slug(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "server" }.take(40)

    private fun uniqueFolder(parent: File, base: String): File {
        var candidate = File(parent, base)
        var n = 2
        while (candidate.exists() && candidate.listFiles()?.isNotEmpty() == true) {
            candidate = File(parent, base + "-" + n)
            n++
        }
        candidate.mkdirs()
        return candidate
    }

    fun runName(svc: VpsService): String = "VPS — " + svc.name

    fun runningEntry(svc: VpsService): RunEntry? =
        RunManager.runs.value.lastOrNull {
            it.folder == svc.folderPath &&
                (it.name == runName(svc) || it.name == "Live — " + svc.name) &&
                it.status == RunStatus.RUNNING
        }

    fun isRunning(svc: VpsService): Boolean = runningEntry(svc) != null

    fun start(context: Context, svc: VpsService): RunEntry =
        runningEntry(svc) ?: RunManager.start(
            context.applicationContext, runName(svc), svc.command, svc.folderPath
        )

    fun stop(svc: VpsService) {
        runningEntry(svc)?.let { RunManager.stop(it.id) }
    }

    fun setAutoStart(context: Context, svc: VpsService, on: Boolean): VpsService {
        val updated = svc.copy(autoStart = on)
        persist(context, services(context).map { if (it.id == svc.id) updated else it })
        VfxLiveDeploy.setAlwaysOnline(context, svc.folderPath, svc.command, svc.name, on)
        return updated
    }

    fun remove(context: Context, svc: VpsService) {
        stop(svc)
        VfxLiveDeploy.setAlwaysOnline(context, svc.folderPath, svc.command, svc.name, false)
        persist(context, services(context).filter { it.id != svc.id })
    }

    fun createWebServer(context: Context, title: String, htmlSource: File?): VpsService {
        val name = title.ifBlank { "My Website" }
        val folder = uniqueFolder(File(root(context), "web"), slug(name))
        val index = File(folder, "index.html")
        if (htmlSource != null && htmlSource.exists()) {
            htmlSource.copyTo(index, overwrite = true)
        } else if (!index.exists()) {
            index.writeText(defaultPage(name))
        }
        val plan = VfxLiveDeploy.prepare(index, name)
        val svc = VpsService(
            id = UUID.randomUUID().toString(),
            name = name,
            kind = "web",
            command = plan.command,
            folderPath = folder.absolutePath,
            port = 8080,
            autoStart = false
        )
        persist(context, services(context) + svc)
        return svc
    }

    fun createCommand(context: Context, name: String, command: String): VpsService {
        val safeName = name.ifBlank { "Service" }
        val folder = uniqueFolder(File(root(context), "cmd"), slug(safeName))
        val svc = VpsService(
            id = UUID.randomUUID().toString(),
            name = safeName,
            kind = "command",
            command = command,
            folderPath = folder.absolutePath,
            port = 0,
            autoStart = false
        )
        persist(context, services(context) + svc)
        return svc
    }

    fun publicDomain(svc: VpsService): String =
        runCatching { File(svc.folderPath, "domain.txt").readText().trim() }.getOrDefault("")

    fun localUrl(svc: VpsService): String {
        val port = runCatching { File(svc.folderPath, "live.port").readText().trim().toInt() }
            .getOrDefault(svc.port)
        return "http://127.0.0.1:" + port + "/" + File(svc.folderPath).name + "/"
    }

    fun localIp(): String {
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase()
                if (!name.startsWith("wlan") && !name.startsWith("eth")) continue
                for (addr in iface.inetAddresses) {
                    val host = addr.hostAddress ?: continue
                    if (addr.isLoopbackAddress || addr.isLinkLocalAddress) continue
                    if (host.contains(":")) continue // IPv4 only
                    return host
                }
            }
            null
        }.getOrNull()?.let { return it }
        return "127.0.0.1"
    }

    fun uptimeText(startedAt: Long): String {
        val mins = ((System.currentTimeMillis() - startedAt) / 60_000).coerceAtLeast(0)
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) h.toString() + "h " + m + "m" else m.toString() + "m"
    }

    fun statusReport(context: Context): String {
        val list = services(context)
        val running = list.count { isRunning(it) }
        return buildString {
            append("VPS (Ubuntu 24.04): ").append(running).append("/").append(list.size)
                .append(" services running · IP ").append(localIp())
            for (svc in list) {
                val entry = runningEntry(svc)
                append("\n- ").append(svc.name).append(" [").append(svc.kind).append("] ")
                if (entry != null) {
                    append("RUNNING (").append(uptimeText(entry.startedAt)).append(")")
                    if (svc.kind == "web") append(" ").append(localUrl(svc))
                    val dom = publicDomain(svc)
                    if (dom.isNotBlank()) append(" public: ").append(dom)
                } else {
                    append("STOPPED")
                }
                if (svc.autoStart) append(" · auto-start ON")
            }
            if (list.isEmpty()) append("\nAbhi koi service nahi hai — pehle ek Web Server ya Command Service banao.")
        }
    }

    /** Deploys a web service to GitHub Pages (true 24x7, phone off pe bhi). Returns the public URL. */
    fun deployGithub(context: Context, svc: VpsService, onStatus: (String) -> Unit = {}): String =
        VfxGithubPages.deploy(context, File(svc.folderPath), File(svc.folderPath).name, onStatus)

    /** Real Ubuntu/Debian VPS setup script (systemd), saved in the VPS folder. */
    fun writeSetupScript(context: Context): File {
        val f = File(root(context), "setup-vps.sh")
        f.writeText(SETUP_SCRIPT.replace("%%D%%", "$"))
        return f
    }

    private fun defaultPage(title: String): String = """
        <!doctype html>
        <html lang="hi"><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <title>${title}</title>
        <style>body{margin:0;font-family:system-ui;background:#0b0f1a;color:#e8ecf5;display:flex;min-height:100vh;align-items:center;justify-content:center;text-align:center}
        .card{padding:24px}h1{font-size:26px;margin:0 0 8px}p{opacity:.75;margin:4px 0}#t{color:#7dd3fc;font-variant-numeric:tabular-nums}</style>
        </head><body><div class="card">
        <h1>${title}</h1>
        <p>Ye tumhara VFX VPS web server hai — live hai!</p>
        <p id="t"></p>
        <script>setInterval(function(){var el=document.getElementById('t');if(el)el.textContent=new Date().toLocaleString();},1000);</script>
        </div></body></html>
    """.trimIndent()

    private const val SETUP_SCRIPT = """
#!/usr/bin/env bash
# VFX AI - asli VPS setup (Ubuntu/Debian). Ye script apne VPS terminal me chalao.
# Pehle is folder ki files VPS par bhejo (phone/PC se), phir:
#   scp -r vfx-site-files ubuntu@<SERVER-IP>:/tmp/
# Files : index.html (aur jo bhi site files hain)
set -e
SUDO=
if [ "%%D%%(id -u)" != "0" ]; then SUDO=sudo; fi
%%D%%SUDO apt-get update -y
%%D%%SUDO apt-get install -y python3 curl
%%D%%SUDO mkdir -p /opt/vfx-site
if [ -d /tmp/vfx-site-files ]; then
  %%D%%SUDO cp -r /tmp/vfx-site-files/. /opt/vfx-site/
fi
cat > /tmp/vfx-site.service <<'UNIT'
[Unit]
Description=VFX AI site server
After=network.target

[Service]
WorkingDirectory=/opt/vfx-site
ExecStart=/usr/bin/python3 -m http.server 8080 --bind 0.0.0.0
Restart=always

[Install]
WantedBy=multi-user.target
UNIT
%%D%%SUDO cp /tmp/vfx-site.service /etc/systemd/system/vfx-site.service
%%D%%SUDO systemctl daemon-reload
%%D%%SUDO systemctl enable --now vfx-site.service
%%D%%SUDO ufw allow 8080/tcp 2>/dev/null || true
echo "Ho gaya! Site: http://<SERVER-IP>:8080/  (SERVER-IP ki jagah apne VPS ka IP likho)"
echo "Status: systemctl status vfx-site.service"
echo "Logs:   journalctl -u vfx-site.service -f"
echo "Restart: systemctl restart vfx-site.service"
"""
}
