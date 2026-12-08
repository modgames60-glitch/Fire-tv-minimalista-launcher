package com.fireminimal.launcher

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * Atalhos para as funções nativas da Fire TV.
 * Cada atalho tem uma lista de intents: tenta na ordem até um abrir.
 *
 * Fire OS 5/6 = API 22-25 | Fire OS 7 = API 28 | Fire OS 8 = API 30.
 * Em versões mais novas algumas telas redirecionam para o menu de Configurações.
 */
object FireTvSystemHelper {

    class Shortcut(val label: String, val intents: List<Intent>)

    val isFireOs7Plus: Boolean get() = Build.VERSION.SDK_INT >= 28
    val isFireOs8Plus: Boolean get() = Build.VERSION.SDK_INT >= 30

    private fun a(action: String) = Intent(action)

    fun shortcuts(): List<Shortcut> {
        val settings = a(Settings.ACTION_SETTINGS)
        val apps = if (Build.VERSION.SDK_INT >= 24)
            a(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)
        else a(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)

        return listOf(
            Shortcut("Configurações", listOf(settings)),
            Shortcut("Wi-Fi", listOf(a(Settings.ACTION_WIFI_SETTINGS), settings)),
            Shortcut("Bluetooth", listOf(a(Settings.ACTION_BLUETOOTH_SETTINGS), settings)),
            Shortcut("Som", listOf(a(Settings.ACTION_SOUND_SETTINGS), settings)),
            Shortcut("Tela", listOf(a(Settings.ACTION_DISPLAY_SETTINGS), settings)),
            Shortcut("Aplicativos", listOf(apps, settings)),
            Shortcut("Espelhamento", listOf(a("android.settings.CAST_SETTINGS"), settings)),
            Shortcut("Busca", listOf(a(Intent.ACTION_ASSIST), a(Intent.ACTION_VOICE_COMMAND))),
            Shortcut("Armazenamento", listOf(a(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), settings)),
            Shortcut("Data e hora", listOf(a(Settings.ACTION_DATE_SETTINGS), settings)),
            Shortcut("Idioma", listOf(a(Settings.ACTION_LOCALE_SETTINGS), settings)),
            Shortcut("Acessibilidade", listOf(a(Settings.ACTION_ACCESSIBILITY_SETTINGS), settings)),
            Shortcut("Sobre / Reiniciar", listOf(a(Settings.ACTION_DEVICE_INFO_SETTINGS), settings))
        )
    }

    /** Tenta cada intent em ordem. Retorna false se nenhum abriu. */
    fun start(ctx: Context, intents: List<Intent>): Boolean {
        for (i in intents) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
                return true
            } catch (e: Exception) {
                // tenta o próximo
            }
        }
        return false
    }
}
