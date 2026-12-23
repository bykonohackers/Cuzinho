package com.meu.assistente

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.io.File

data class Estado(val ram: Float, val disco: Float, val bateria: Int, val temperatura: Float, val saude: String,
    val ramTexto: String, val discoTexto: String)

object Sistema {
    fun estado(c: Context): Estado {
        val m = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        val d = StatFs(Environment.getDataDirectory().path)
        val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val nivel = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val saude = when (b?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "boa"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "superaquecida"
            else -> "verificar"
        }
        return Estado(
            1f - m.availMem.toFloat() / m.totalMem, 1f - d.availableBytes.toFloat() / d.totalBytes,
            nivel, (b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f, saude,
            "${Arquivos.tamanho(m.availMem)} livres", "${Arquivos.tamanho(d.availableBytes)} livres",
        )
    }

    fun apps(c: Context): List<ResolveInfo> = c.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != c.packageName }

    /** Copia o APK (e as partes, se houver) para Download/PsychoDuck. */
    fun backup(c: Context, app: ResolveInfo): Int {
        val info = app.activityInfo.applicationInfo
        val pasta = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "PsychoDuck/${app.activityInfo.packageName}").apply { mkdirs() }
        val partes = listOf(info.sourceDir) + info.splitSourceDirs.orEmpty()
        partes.forEach { File(it).copyTo(File(pasta, File(it).name), overwrite = true) }
        return partes.size
    }

    fun permissoesSensiveis(c: Context, pacote: String): List<String> {
        val pm = c.packageManager
        val info = pm.getPackageInfo(pacote, PackageManager.GET_PERMISSIONS)
        return info.requestedPermissions.orEmpty().filterIndexed { i, nome ->
            val concedida = (info.requestedPermissionsFlags!![i] and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            concedida && runCatching { pm.getPermissionInfo(nome, 0).protection == PermissionInfo.PROTECTION_DANGEROUS }.getOrDefault(false)
        }.map { it.substringAfterLast('.') }
    }

    /** O Android não deixa renomear apps de terceiros; cria um atalho com o nome escolhido. */
    fun atalho(c: Context, app: ResolveInfo, nome: String): Boolean {
        val gerente = c.getSystemService(ShortcutManager::class.java)
        if (!gerente.isRequestPinShortcutSupported) return false
        val intent = c.packageManager.getLaunchIntentForPackage(app.activityInfo.packageName) ?: return false
        val figura = app.loadIcon(c.packageManager)
        val bitmap = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
        figura.setBounds(0, 0, 192, 192)
        figura.draw(android.graphics.Canvas(bitmap))
        val atalho = ShortcutInfo.Builder(c, "${app.activityInfo.packageName}:$nome")
            .setShortLabel(nome).setIcon(Icon.createWithBitmap(bitmap)).setIntent(intent).build()
        return gerente.requestPinShortcut(atalho, null)
    }
}
