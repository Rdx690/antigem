package ai.antigem.data.vfx

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ai.antigem.data.run.RunManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * Always-Online boot restore: after the phone reboots, every project the user marked
 * "Always Online" in My Domains is started again as a background run (local server +
 * its supervisor loop), so domains come back without touching the phone. Best effort:
 * projects whose folder vanished are skipped.
 */
class VfxBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext
                VfxLiveDeploy.alwaysOnlineList(app).forEach { dep ->
                    if (File(dep.folderPath).exists()) {
                        runCatching { RunManager.start(app, "Live — " + dep.name, dep.command, dep.folderPath) }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
