package com.dxzhsensi.app

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Html
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class TouchView(c: Context, private val onCount: (Int) -> Unit) : View(c) {
    private val pts = ArrayList<FloatArray>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#A855F7") }
    fun clear() { pts.clear(); invalidate() }
    override fun onDraw(c: Canvas) { for (p in pts) c.drawCircle(p[0], p[1], 7f, paint) }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        for (h in 0 until e.historySize) for (i in 0 until e.pointerCount)
            pts.add(floatArrayOf(e.getHistoricalX(i, h), e.getHistoricalY(i, h)))
        for (i in 0 until e.pointerCount) pts.add(floatArrayOf(e.getX(i), e.getY(i)))
        if (pts.size > 4000) pts.subList(0, 1000).clear()
        val up = e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL
        onCount(if (up) 0 else e.pointerCount)
        invalidate()
        return true
    }
}

class MainActivity : Activity() {
    private val games = linkedMapOf(
        "Free Fire" to "com.dts.freefireth", "Free Fire MAX" to "com.dts.freefiremax",
        "Roblox" to "com.roblox.client", "Minecraft" to "com.mojang.minecraftpe",
        "PUBG Mobile" to "com.tencent.ig", "Call of Duty Mobile" to "com.activision.callofduty.shooter"
    )
    private val levels = listOf("0.8", "0.7", "0.6", "0.5")
    private val purple = Color.parseColor("#A855F7")
    private val panel = Color.parseColor("#1A1326")
    private val gray = Color.parseColor("#9B9BA8")
    private lateinit var pages: List<View>
    private lateinit var tabs: List<TextView>
    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var gameSp: Spinner
    private lateinit var resSp: Spinner
    private lateinit var swRes: Switch
    private lateinit var swHz: Switch
    private lateinit var styleSp: Spinner
    private lateinit var fineSb: SeekBar
    private lateinit var fineTv: TextView
    private lateinit var sensTv: TextView
    private lateinit var lagTv: TextView
    private lateinit var lagInfo: TextView

    private val onBinder = Shizuku.OnBinderReceivedListener { runOnUiThread { refresh() } }
    private val onDead = Shizuku.OnBinderDeadListener { runOnUiThread { refresh() } }
    private val onPerm = Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread { refresh() } }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun box(color: Int, r: Int = 16, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(1), stroke)
    }
    private fun label(t: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply { text = t; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD) }
    private fun button(t: String, filled: Boolean = true, onClick: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
        background = if (filled) box(purple) else box(panel, 14, purple)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) }
    }
    private fun spinner(items: List<String>) = Spinner(this).apply {
        adapter = object : ArrayAdapter<String>(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items) {
            override fun getView(p: Int, v: View?, g: ViewGroup): View =
                (super.getView(p, v, g) as TextView).apply { setTextColor(Color.WHITE) }
            override fun getDropDownView(p: Int, v: View?, g: ViewGroup): View =
                (super.getDropDownView(p, v, g) as TextView).apply { setTextColor(Color.WHITE); setBackgroundColor(panel) }
        }
    }
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    private fun scroll(block: (LinearLayout) -> Unit): ScrollView {
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(20))
        }
        block(l)
        return ScrollView(this).apply { addView(l) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPerm)

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#07020F"))
        }
        main.addView(TextView(this).apply {
            text = Html.fromHtml("DXZH<font color='#A855F7'>SENSI</font>", Html.FROM_HTML_MODE_LEGACY)
            textSize = 30f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD_ITALIC)
            gravity = Gravity.CENTER; setPadding(0, dp(40), 0, dp(8))
        })
        val frame = FrameLayout(this)
        main.addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
        pages = listOf<View>(homePage(), sensiPage(), toquePage(), lagPage())
        pages.forEach { frame.addView(it) }

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(panel); setPadding(0, dp(4), 0, dp(14))
        }
        tabs = listOf("Início", "Sensi", "Toque", "Lag").mapIndexed { i, n ->
            TextView(this).apply {
                text = n; textSize = 14f; gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12))
                setOnClickListener { show(i) }
            }
        }
        tabs.forEach { nav.addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
        main.addView(nav)
        setContentView(main)
        show(0)
        refresh()
    }

    private fun show(i: Int) {
        pages.forEachIndexed { k, v -> v.visibility = if (k == i) View.VISIBLE else View.GONE }
        tabs.forEachIndexed { k, t ->
            t.setTextColor(if (k == i) purple else gray)
            t.setTypeface(null, if (k == i) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun homePage() = scroll { p ->
        status = label("", 14f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; setPadding(dp(12), dp(14), dp(12), dp(14))
            background = box(panel, 14, purple)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
            setOnClickListener {
                try {
                    if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
                        Shizuku.requestPermission(1)
                } catch (e: Throwable) {}
            }
        }
        p.addView(status)
        p.addView(label("Jogo", 13f, gray).apply { setPadding(0, dp(18), 0, 0) })
        gameSp = spinner(games.keys.toList()); p.addView(gameSp)
        swRes = Switch(this).apply { text = "Resolução dinâmica do jogo"; setTextColor(Color.WHITE); setPadding(0, dp(14), 0, 0) }
        p.addView(swRes)
        resSp = spinner(listOf("80%", "70%", "60%", "50%")).apply { setSelection(1) }
        p.addView(resSp)
        swHz = Switch(this).apply { text = "Forçar 120 Hz"; setTextColor(Color.WHITE); setPadding(0, dp(14), 0, dp(6)) }
        p.addView(swHz)
        p.addView(button("⚡  OTIMIZAR E INICIAR") { otimizar() })
        p.addView(button("Limpar cache e liberar RAM", false) {
            run("pm trim-caches 999G; am kill-all") { log.text = it.ifBlank { "Cache limpo e RAM liberada." } }
        })
        p.addView(button("Restaurar padrões", false) {
            run("cmd game reset ${pkg()}; settings delete system min_refresh_rate; settings delete system peak_refresh_rate") {
                log.text = it.ifBlank { "Padrões restaurados." }
            }
        })
        log = label("", 12f, gray).apply { setPadding(0, dp(16), 0, 0) }
        p.addView(log)
    }

    private fun sensText(): String {
        val b = intArrayOf(155, 175, 190, 200)[styleSp.selectedItemPosition] + fineSb.progress - 20
        return listOf("Geral" to b, "Ponto vermelho" to b - 7, "Mira 2×" to b - 18,
            "Mira 4×" to b - 35, "Mira AWM" to b - 50, "Olhadinha" to b - 10)
            .joinToString("\n") { it.first + ": " + it.second.coerceIn(0, 200) }
    }

    private fun sensiPage() = scroll { p ->
        p.addView(label("Gerador de sensibilidade", 18f, Color.WHITE, true))
        p.addView(label("Valores de referência para testar no treino", 12f, gray))
        styleSp = spinner(listOf("Controle", "Equilibrada", "Rápida", "Ultra")).apply { setSelection(1) }
        p.addView(styleSp)
        fineTv = label("", 13f, gray).apply { setPadding(0, dp(14), 0, 0) }
        p.addView(fineTv)
        fineSb = SeekBar(this).apply { max = 40; progress = 20 }
        p.addView(fineSb)
        sensTv = label("", 20f, Color.WHITE, true).apply {
            setPadding(dp(14), dp(14), dp(14), dp(14)); background = box(panel, 14, purple)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) }
        }
        p.addView(sensTv)
        p.addView(button("Copiar valores") {
            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("sensi", sensText()))
            toast("Valores copiados")
        })
        fun upd() { fineTv.text = "Ajuste fino: " + (fineSb.progress - 20); sensTv.text = sensText() }
        styleSp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) { upd() }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
        fineSb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) { upd() }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        upd()
    }

    private fun toquePage(): View {
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(12))
        }
        val cnt = label("Toque, segure e arraste. Contatos: 0", 13f, gray)
        val tv = TouchView(this) { n -> cnt.text = "Toque, segure e arraste. Contatos: " + n }
        tv.background = box(Color.parseColor("#0D0818"), 16, purple)
        l.addView(cnt)
        l.addView(tv, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) })
        l.addView(button("Limpar teste", false) { tv.clear() })
        return l
    }

    private fun lagPage() = scroll { p ->
        p.addView(label("Lock Lag", 18f, Color.WHITE, true))
        p.addView(label("Mede o ping da internet. Precisa do Shizuku conectado.", 12f, gray))
        lagTv = label("-- ms", 44f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(24), 0, dp(8)) }
        p.addView(lagTv)
        lagInfo = label("Pronto para analisar", 14f, gray).apply { gravity = Gravity.CENTER }
        p.addView(lagInfo)
        p.addView(button("Analisar conexão") {
            if (!ready()) {
                lagInfo.text = "Conecte o Shizuku primeiro"
            } else {
                lagInfo.text = "Medindo..."
                run("ping -c 4 -W 2 8.8.8.8") { out ->
                    val ms = Regex("= [\\d.]+/([\\d.]+)/").find(out)?.groupValues?.get(1)?.toDoubleOrNull()
                    if (ms == null) {
                        lagTv.text = "-- ms"; lagInfo.text = "Sem resposta. Verifique a internet."
                    } else {
                        lagTv.text = ms.toInt().toString() + " ms"
                        lagInfo.text = if (ms < 60) "Conexão ótima" else if (ms < 120) "Conexão boa" else "Conexão instável"
                    }
                }
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPerm)
    }

    private fun pkg() = games.values.toList()[gameSp.selectedItemPosition]

    private fun ready(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Throwable) { false }

    private fun refresh() {
        if (!::status.isInitialized) return
        val (t, c) = try {
            when {
                !Shizuku.pingBinder() -> "Shizuku desconectado. Abra o Shizuku e inicie o serviço." to "#FF5A5F"
                Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> "Shizuku ligado. Toque aqui para dar permissão." to "#FFC857"
                else -> "Shizuku conectado" to "#2EE27A"
            }
        } catch (e: Throwable) { "Shizuku indisponível" to "#FF5A5F" }
        status.text = t; status.setTextColor(Color.parseColor(c))
    }

    private fun run(cmd: String, done: (String) -> Unit) {
        if (!ready()) { toast("Conecte o Shizuku e dê a permissão"); return }
        thread {
            val out = try {
                val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
                m.isAccessible = true
                val p = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
                val text = p.inputStream.bufferedReader().readText() + p.errorStream.bufferedReader().readText()
                p.waitFor(); text.trim()
            } catch (e: Throwable) { "Erro: " + e.message }
            runOnUiThread { done(out) }
        }
    }

    private fun otimizar() {
        val p = pkg()
        val cmds = mutableListOf("am kill-all")
        if (swRes.isChecked) cmds += "cmd game set --mode performance --downscale ${levels[resSp.selectedItemPosition]} $p"
        if (swHz.isChecked) cmds += "settings put system min_refresh_rate 120.0; settings put system peak_refresh_rate 120.0"
        run(cmds.joinToString("; ")) { out ->
            log.text = out.ifBlank { "Otimização aplicada." }
            val i = packageManager.getLaunchIntentForPackage(p)
            if (i != null) startActivity(i) else toast("Jogo não instalado")
        }
    }
}
