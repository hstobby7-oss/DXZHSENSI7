package com.dxzhsensi.app

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Html
import android.view.View
import android.view.ViewGroup
import android.widget.*
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val games = linkedMapOf(
        "Free Fire" to "com.dts.freefireth", "Free Fire MAX" to "com.dts.freefiremax",
        "Roblox" to "com.roblox.client", "Minecraft" to "com.mojang.minecraftpe",
        "PUBG Mobile" to "com.tencent.ig", "Call of Duty Mobile" to "com.activision.callofduty.shooter"
    )
    private val levels = listOf("0.8", "0.7", "0.6", "0.5")
    private val purple = Color.parseColor("#A855F7")
    private val panel = Color.parseColor("#1A1326")
    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var gameSp: Spinner
    private lateinit var resSp: Spinner
    private lateinit var swRes: Switch
    private lateinit var swHz: Switch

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

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPerm)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(44), dp(18), dp(28)) }
        root.addView(TextView(this).apply {
            text = Html.fromHtml("DXZH<font color='#A855F7'>SENSI</font>", Html.FROM_HTML_MODE_LEGACY)
            textSize = 34f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD_ITALIC); gravity = android.view.Gravity.CENTER
        })
        status = label("", 14f, Color.WHITE, true).apply {
            gravity = android.view.Gravity.CENTER; setPadding(dp(12), dp(14), dp(12), dp(14))
            background = box(panel, 14, purple)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) }
            setOnClickListener {
                try { if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(1) } catch (e: Throwable) {}
            }
        }
        root.addView(status)
        root.addView(label("Jogo", 13f, Color.parseColor("#9B9BA8")).apply { setPadding(0, dp(18), 0, 0) })
        gameSp = spinner(games.keys.toList()); root.addView(gameSp)
        swRes = Switch(this).apply { text = "Resolução dinâmica do jogo"; setTextColor(Color.WHITE); setPadding(0, dp(14), 0, 0) }
        root.addView(swRes)
        resSp = spinner(listOf("80%", "70%", "60%", "50%")).apply { setSelection(1) }
        root.addView(resSp)
        swHz = Switch(this).apply { text = "Forçar 120 Hz"; setTextColor(Color.WHITE); setPadding(0, dp(14), 0, dp(6)) }
        root.addView(swHz)
        root.addView(button("⚡  OTIMIZAR E INICIAR") { otimizar() })
        root.addView(button("Limpar cache e liberar RAM", false) {
            run("pm trim-caches 999G; am kill-all") { log.text = it.ifBlank { "Cache limpo e RAM liberada." } }
        })
        root.addView(button("Restaurar padrões", false) {
            run("cmd game reset ${pkg()}; settings delete system min_refresh_rate; settings delete system peak_refresh_rate") {
                log.text = it.ifBlank { "Padrões restaurados." }
            }
        })
        log = label("", 12f, Color.parseColor("#9B9BA8")).apply { setPadding(0, dp(16), 0, 0) }
        root.addView(log)

        setContentView(ScrollView(this).apply { setBackgroundColor(Color.parseColor("#07020F")); addView(root) })
        refresh()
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
            } catch (e: Throwable) { "Erro: ${e.message}" }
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
