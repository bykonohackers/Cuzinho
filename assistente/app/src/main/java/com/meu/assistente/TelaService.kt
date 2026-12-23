package com.meu.assistente

import android.accessibilityservice.AccessibilityService
import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class TelaService : AccessibilityService() {
    companion object { var ativo: TelaService? = null }

    override fun onServiceConnected() { ativo = this }
    override fun onDestroy() { ativo = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun textoDaTela(): String {
        val partes = LinkedHashSet<String>()
        fun andar(no: AccessibilityNodeInfo?) {
            if (no == null || partes.size > 80) return
            if (no.isVisibleToUser && !no.isPassword) {
                (no.text ?: no.contentDescription)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { partes.add(it) }
            }
            for (i in 0 until no.childCount) andar(no.getChild(i))
        }
        andar(rootInActiveWindow)
        return partes.joinToString(". ").take(1500)
    }

    private fun porId(id: String) = rootInActiveWindow?.findAccessibilityNodeInfosByViewId(id)?.firstOrNull()

    fun enderecoDoSite(): String? = listOf(
        "com.android.chrome:id/url_bar",
        "com.mi.globalbrowser:id/url",
        "com.brave.browser:id/url_bar",
        "com.microsoft.emmx:id/url_bar",
        "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
    ).firstNotNullOfOrNull { porId(it)?.text?.toString() }

    fun tocarEnviarWhatsApp(): Boolean =
        (porId("com.whatsapp:id/send") ?: porId("com.whatsapp.w4b:id/send"))
            ?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true

    fun capturar(fim: (android.net.Uri?) -> Unit) {
        takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
            override fun onSuccess(s: ScreenshotResult) {
                val salvo = runCatching {
                    val buffer = s.hardwareBuffer
                    val img = Bitmap.wrapHardwareBuffer(buffer, s.colorSpace)!!.copy(Bitmap.Config.ARGB_8888, false)
                    buffer.close()
                    val dados = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "psycho_${System.currentTimeMillis()}.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Psycho")
                    }
                    val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, dados)!!
                    contentResolver.openOutputStream(uri)!!.use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    uri
                }.getOrNull()
                fim(salvo)
            }
            override fun onFailure(errorCode: Int) = fim(null)
        })
    }
}
