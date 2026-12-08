package com.fireminimal.launcher

import android.content.Context

/** Persistência local: favoritos (ordem) e apps ocultos. */
class AppStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)

    fun initialized() = p.contains("pinned")

    fun pinned(): MutableList<String> =
        (p.getString("pinned", "") ?: "").split("\n").filter { it.isNotBlank() }.toMutableList()

    fun savePinned(list: List<String>) {
        p.edit().putString("pinned", list.joinToString("\n")).apply()
    }

    fun hidden(): MutableSet<String> = HashSet(p.getStringSet("hidden", emptySet()) ?: emptySet())

    private fun saveHidden(s: Set<String>) {
        p.edit().putStringSet("hidden", HashSet(s)).apply()
    }

    fun pin(pkg: String) {
        val l = pinned()
        if (pkg !in l) { l.add(pkg); savePinned(l) }
    }

    fun unpin(pkg: String) {
        val l = pinned(); l.remove(pkg); savePinned(l)
    }

    fun move(pkg: String, delta: Int) {
        val l = pinned()
        val i = l.indexOf(pkg)
        val j = i + delta
        if (i < 0 || j < 0 || j >= l.size) return
        l.removeAt(i); l.add(j, pkg); savePinned(l)
    }

    fun hide(pkg: String) {
        val s = hidden(); s.add(pkg); saveHidden(s); unpin(pkg)
    }

    fun unhide(pkg: String) {
        val s = hidden(); s.remove(pkg); saveHidden(s)
    }
}
