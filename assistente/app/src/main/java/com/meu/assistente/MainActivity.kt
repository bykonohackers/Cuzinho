package com.meu.assistente

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var conversa: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        conversa = TextView(this).apply {
            textSize = 18f
            text = "Diga, por exemplo: \"abre WhatsApp\" ou \"apaga <nome do app>\".\n"
        }
        val campo = EditText(this).apply {
            hint = "Seu pedido"
            isSingleLine = true
        }
        val enviar = Button(this).apply {
            text = "Enviar"
            setOnClickListener {
                val frase = campo.text.toString()
                if (frase.isNotBlank()) {
                    campo.text.clear()
                    atender(frase)
                }
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(32, 32, 32, 32)
            addView(ScrollView(context).apply { addView(conversa) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(campo)
            addView(enviar)
        })
    }

    private fun dizer(texto: String) = conversa.append("\n$texto\n")

    private fun nome(app: ResolveInfo) = app.loadLabel(packageManager).toString()

    private fun appsInstalados(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0).distinctBy { it.activityInfo.packageName }
    }

    private fun atender(frase: String) {
        dizer("Você: $frase")
        val comando = interpretar(frase)
            ?: return dizer("Não entendi. Comece com \"abre\" ou \"apaga\".")
        val achados = procurar(comando.alvo, appsInstalados(), ::nome)
        when {
            achados.isEmpty() -> dizer("Não achei o app \"${comando.alvo}\".")
            achados.size > 1 -> dizer("Achei vários: ${achados.joinToString { nome(it) }}. Repita com o nome completo.")
            comando.acao == Acao.ABRIR -> abrir(achados[0])
            else -> apagar(achados[0])
        }
    }

    private fun abrir(app: ResolveInfo) {
        val intent = packageManager.getLaunchIntentForPackage(app.activityInfo.packageName)
            ?: return dizer("Não consigo abrir ${nome(app)}.")
        dizer("Abrindo ${nome(app)}.")
        startActivity(intent)
    }

    private fun apagar(app: ResolveInfo) {
        if (app.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0) {
            return dizer("${nome(app)} veio com o celular e não dá para apagar por aqui.")
        }
        AlertDialog.Builder(this)
            .setTitle("Apagar ${nome(app)}?")
            .setMessage("Os dados do app no celular podem ser perdidos.")
            .setPositiveButton("Sim") { _, _ ->
                startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.activityInfo.packageName}")))
            }
            .setNegativeButton("Não") { _, _ -> dizer("Cancelado.") }
            .show()
    }
}
