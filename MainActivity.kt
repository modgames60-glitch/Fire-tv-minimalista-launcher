package com.fireminimal.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {

    private class AppItem(val pkg: String, val label: String, val icon: Drawable, val banner: Boolean)

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    private val CELL = 132 // largura do cartão em dp

    private lateinit var store: AppStore
    private lateinit var scroll: ScrollView
    private lateinit var listHost: LinearLayout
    private lateinit var greeting: TextView
    private lateinit var net: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var all: List<AppItem> = emptyList()
    private val cells = ArrayList<View>()

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { reload() }
    }
    private val ticker = object : Runnable {
        override fun run() { updateStatus(); handler.postDelayed(this, 20000) }
    }

    // ---------- ciclo de vida ----------

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = AppStore(this)
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        setContentView(buildRoot())
    }

    override fun onStart() {
        super.onStart()
        val f = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply {
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        registerReceiver(pkgReceiver, f)
    }

    override fun onStop() {
        super.onStop()
        try { unregisterReceiver(pkgReceiver) } catch (e: Exception) { }
    }

    override fun onResume() {
        super.onResume()
        reload()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Botão Home pressionado: volta ao topo
        scroll.smoothScrollTo(0, 0)
        cells.firstOrNull()?.requestFocus()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        // launcher não fecha com Voltar
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.keyCode == KeyEvent.KEYCODE_MENU) {
            val pkg = currentFocus?.tag as? String
            if (pkg != null) {
                if (e.action == KeyEvent.ACTION_UP) showMenu(pkg)
                return true
            }
        }
        return super.dispatchKeyEvent(e)
    }

    // ---------- interface ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun bg(focused: Boolean, r: Int) = GradientDrawable().apply {
        cornerRadius = dp(r).toFloat()
        setColor(if (focused) 0x40FFFFFF else 0x1FFFFFFF)
        if (focused) setStroke(dp(2), Color.WHITE)
    }

    /** Anel de foco + escala 1.06x para o controle remoto. */
    private fun focusFx(v: View, r: Int) {
        v.isFocusable = true
        v.isClickable = true
        v.background = bg(false, r)
        v.onFocusChangeListener = View.OnFocusChangeListener { x, f ->
            x.background = bg(f, r)
            val s = if (f) 1.06f else 1f
            x.animate().scaleX(s).scaleY(s).setDuration(120).start()
        }
    }

    private fun buildRoot(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#0B0F17"), Color.parseColor("#111827"), Color.parseColor("#1B2540"))
            )
        }
        scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(48), dp(28), dp(48), dp(8))
            clipChildren = false
        }

        // cabeçalho: relógio + data + saudação  |  status de rede
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val clock = TextClock(this).apply {
            format12Hour = "HH:mm"
            format24Hour = "HH:mm"
            textSize = 56f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        val date = TextClock(this).apply {
            format12Hour = "EEEE, d 'de' MMMM"
            format24Hour = "EEEE, d 'de' MMMM"
            textSize = 18f
            setTextColor(Color.parseColor("#D1D5DB"))
        }
        greeting = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#9CA3AF"))
        }
        left.addView(clock)
        left.addView(date)
        left.addView(greeting)

        net = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setOnClickListener { go(FireTvSystemHelper.shortcuts()[1].intents) }
        }
        focusFx(net, 20)

        header.addView(left, LinearLayout.LayoutParams(0, WRAP, 1f))
        header.addView(net, LinearLayout.LayoutParams(WRAP, WRAP))
        content.addView(header)

        listHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
        }
        content.addView(listHost)

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        root.addView(buildDock(), LinearLayout.LayoutParams(MATCH, WRAP))
        return root
    }

    /** Barra inferior com atalhos das funções da Fire TV. */
    private fun buildDock(): View {
        val hsv = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(48), dp(6), dp(48), dp(14))
            clipToPadding = false
            clipChildren = false
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            clipChildren = false
        }
        for (s in FireTvSystemHelper.shortcuts()) {
            row.addView(pill(s.label) {
                if (!FireTvSystemHelper.start(this, s.intents)) toast("Indisponível neste Fire TV")
            })
        }
        row.addView(pill("Ocultos") { showHidden() })
        hsv.addView(row)
        return hsv
    }

    private fun pill(text: String, onClick: () -> Unit): TextView {
        val t = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(9), dp(16), dp(9))
            setOnClickListener { onClick() }
        }
        focusFx(t, 20)
        t.layoutParams = LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(10) }
        return t
    }

    private fun title(s: String) = TextView(this).apply {
        text = s
        textSize = 15f
        letterSpacing = 0.06f
        setTextColor(Color.parseColor("#9CA3AF"))
        setPadding(dp(8), dp(18), 0, dp(4))
    }

    private fun cell(item: AppItem): View {
        val w = dp(CELL)
        val iw = w - dp(12)
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(6), dp(6), dp(8))
            tag = item.pkg
        }
        focusFx(c, 14)
        val img = ImageView(this).apply {
            setImageDrawable(item.icon)
            scaleType = if (item.banner) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
        }
        c.addView(img, LinearLayout.LayoutParams(iw, iw * 9 / 16))
        val t = TextView(this).apply {
            text = item.label
            textSize = 12f
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        c.addView(t, LinearLayout.LayoutParams(iw, WRAP))
        c.setOnClickListener { launch(item.pkg) }
        c.setOnLongClickListener { showMenu(item.pkg); true }
        c.layoutParams = LinearLayout.LayoutParams(w, WRAP).apply { rightMargin = dp(12) }
        return c
    }

    // ---------- dados ----------

    private fun loadApps(): List<AppItem> {
        val pm = packageManager
        val seen = LinkedHashMap<String, AppItem>()
        // Leanback primeiro: traz o banner de TV
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val q = Intent(Intent.ACTION_MAIN).addCategory(cat)
            for (ri in pm.queryIntentActivities(q, 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg == packageName || seen.containsKey(pkg)) continue
                val banner: Drawable? = try { ri.activityInfo.loadBanner(pm) } catch (e: Exception) { null }
                val icon: Drawable = banner ?: ri.loadIcon(pm)
                seen[pkg] = AppItem(pkg, ri.loadLabel(pm).toString(), icon, banner != null)
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    private fun reload() {
        all = loadApps()
        if (!store.initialized()) {
            val defaults = listOf(
                "com.netflix.ninja", "com.amazon.firetv.youtube",
                "com.amazon.firebat", "com.disney.disneyplus"
            )
            store.savePinned(defaults.filter { d -> all.any { it.pkg == d } })
        }
        val hidden = store.hidden()
        val visible = all.filter { it.pkg !in hidden }
        val pinned = store.pinned().mapNotNull { p -> visible.firstOrNull { it.pkg == p } }
        val focusedPkg = currentFocus?.tag as? String

        cells.clear()
        listHost.removeAllViews()

        listHost.addView(title("FAVORITOS"))
        if (pinned.isEmpty()) {
            listHost.addView(TextView(this).apply {
                text = "Segure OK (ou aperte Menu) em um app para fixar aqui."
                textSize = 14f
                setTextColor(Color.parseColor("#6B7280"))
                setPadding(dp(8), dp(8), 0, dp(8))
            })
        } else {
            val hsv = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                setPadding(dp(8), dp(6), dp(8), dp(6))
                clipToPadding = false
                clipChildren = false
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                clipChildren = false
            }
            for (it in pinned) { val c = cell(it); cells.add(c); row.addView(c) }
            hsv.addView(row)
            listHost.addView(hsv)
        }

        listHost.addView(title("TODOS OS APLICATIVOS"))
        val dm = resources.displayMetrics
        val widthDp = dm.widthPixels / dm.density
        val cols = Math.max(3, ((widthDp - 96 + 12) / (CELL + 12)).toInt())
        var rowLayout: LinearLayout? = null
        for ((idx, item) in visible.withIndex()) {
            if (idx % cols == 0) {
                rowLayout = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                    clipChildren = false
                }
                listHost.addView(rowLayout)
            }
            val c = cell(item)
            cells.add(c)
            rowLayout!!.addView(c)
        }

        // devolve o foco depois de reconstruir a lista
        val target = cells.firstOrNull { it.tag == focusedPkg } ?: cells.firstOrNull()
        target?.post { target.requestFocus() }
        updateStatus()
    }

    private fun updateStatus() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        @Suppress("DEPRECATION")
        val ni = try { cm.activeNetworkInfo } catch (e: Exception) { null }
        @Suppress("DEPRECATION")
        net.text = when {
            ni == null || !ni.isConnected -> "Sem rede"
            ni.type == ConnectivityManager.TYPE_ETHERNET -> "Ethernet"
            ni.type == ConnectivityManager.TYPE_WIFI -> "Wi-Fi conectado"
            else -> "Conectado"
        }
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        greeting.text = when {
            h < 5 -> "Boa madrugada"
            h < 12 -> "Bom dia"
            h < 18 -> "Boa tarde"
            else -> "Boa noite"
        }
    }

    // ---------- ações ----------

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun go(intents: List<Intent>) {
        if (!FireTvSystemHelper.start(this, intents)) toast("Indisponível neste Fire TV")
    }

    private fun launch(pkg: String) {
        val i = packageManager.getLeanbackLaunchIntentForPackage(pkg)
            ?: packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) { toast("Não foi possível abrir"); return }
        try { startActivity(i) } catch (e: Exception) { toast("Não foi possível abrir") }
    }

    private fun showMenu(pkg: String) {
        val item = all.firstOrNull { it.pkg == pkg } ?: return
        val labels = ArrayList<String>()
        val actions = ArrayList<() -> Unit>()
        if (pkg in store.pinned()) {
            labels.add("Desafixar dos favoritos"); actions.add { store.unpin(pkg); reload() }
            labels.add("Mover para a esquerda"); actions.add { store.move(pkg, -1); reload() }
            labels.add("Mover para a direita"); actions.add { store.move(pkg, 1); reload() }
        } else {
            labels.add("Fixar nos favoritos"); actions.add { store.pin(pkg); reload() }
        }
        labels.add("Informações do app")
        actions.add { go(listOf(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))) }
        labels.add("Ocultar"); actions.add { store.hide(pkg); reload() }
        labels.add("Desinstalar")
        actions.add { go(listOf(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))) }

        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog)
            .setTitle(item.label)
            .setItems(labels.toTypedArray()) { _, which -> actions[which]() }
            .show()
    }

    private fun showHidden() {
        val hidden = store.hidden().toList()
        val items = all.filter { it.pkg in hidden }
        if (items.isEmpty()) { toast("Nenhum app oculto"); return }
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog)
            .setTitle("Mostrar novamente")
            .setItems(items.map { it.label }.toTypedArray()) { _, which ->
                store.unhide(items[which].pkg); reload()
            }
            .show()
    }
}
