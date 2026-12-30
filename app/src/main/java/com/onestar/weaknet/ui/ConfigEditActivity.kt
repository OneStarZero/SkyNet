package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.onestar.weaknet.data.Presets
import com.onestar.weaknet.data.Profile
import com.onestar.weaknet.data.Store
import com.onestar.weaknet.net.State

class ConfigEditActivity : Activity() {
    private var editId: String? = null
    private var protoBits = 15
    private var delayModel = 0
    private var lossModel = 0
    private val cells = ArrayList<EditText>()
    private val protoChips = ArrayList<TextView>()
    private val dmChips = ArrayList<TextView>()
    private val lmChips = ArrayList<TextView>()
    private lateinit var nameEdit: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Ui.applyWindow(this)
        editId = intent.getStringExtra("id")
        val from = intent.getStringExtra("from")
        val base = Store.profiles().firstOrNull { it.id == (editId ?: from) }
        val v = build(base)
        setContentView(v)
        Ui.fadeIn(v)
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Ui.rect(this@ConfigEditActivity, Pal.card, 18, Pal.stroke)
        setPadding(dp(14), dp(8), dp(14), dp(8))
    }

    private fun field(parent: LinearLayout, label: String, value: Int, store: Boolean = true): EditText {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        r.addView(Ui.text(this, label, 14f, Pal.text), lp(0, -2, 1f))
        val e = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true); textSize = 14f; gravity = Gravity.CENTER
            setTextColor(Pal.text); setHintTextColor(Pal.sub); hint = "0"
            background = Ui.rect(this@ConfigEditActivity, Pal.input, 10, Pal.stroke)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setText(if (value == 0) "" else value.toString())
        }
        r.addView(e, lp(dp(112), -2))
        parent.addView(r, lp(-1, -2).apply { topMargin = dp(4); bottomMargin = dp(4) })
        if (store) cells.add(e)
        return e
    }

    private fun build(base: Profile?): View {
        val a = base?.toArray() ?: IntArray(14)
        protoBits = base?.protocol ?: 15
        delayModel = base?.delayModel ?: 0
        lossModel = base?.lossModel ?: 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), Ui.statusBarHeight(this@ConfigEditActivity) + dp(6), dp(14), dp(10))
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = Ui.text(this, "←", 24f, Pal.text, true).apply { setPadding(dp(4), dp(6), dp(16), dp(6)) }
        back.setOnClickListener { finish() }
        bar.addView(back)
        bar.addView(Ui.text(this, if (editId != null) "编辑配置" else "新建配置", 22f, Pal.text, true))
        root.addView(bar)

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val nameCard = card()
        val nr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        nr.addView(Ui.text(this, "名称", 14f, Pal.text, true), lp(0, -2, 1f))
        nameEdit = EditText(this).apply {
            setSingleLine(true); textSize = 15f; gravity = Gravity.END
            setTextColor(Pal.text); setHintTextColor(Pal.sub); hint = "未命名"
            background = null
            val n = when {
                editId != null -> base?.name ?: ""
                base != null -> base.name + " 副本"
                else -> ""
            }
            setText(n)
        }
        nr.addView(nameEdit, lp(dp(180), -2))
        nameCard.addView(nr)
        col.addView(nameCard, lp(-1, -2).apply { topMargin = dp(10) })
        col.addView(Ui.text(this, "提示:带宽 kbps,随机丢包 %,延时、抖动、连续丢包 ms;0 表示不启用", 11f, Pal.sub)
            .apply { setPadding(dp(4), dp(8), dp(4), dp(4)) })

        val items = listOf(1 to "延时 ms", 2 to "抖动 ±ms", 0 to "带宽 kbps", 3 to "随机丢包 % (0-100)",
            4 to "连续放行 ms", 5 to "连续丢包 ms", 6 to "突发发送 ms")
        val tmp = arrayOfNulls<EditText>(14)
        for (k in 0..1) {
            val c = card()
            c.addView(Ui.text(this, if (k == 0) "上行" else "下行", 13f, Pal.accent, true))
            for ((r, label) in items) tmp[r * 2 + k] = field(c, label, a[r * 2 + k], false)
            col.addView(c, lp(-1, -2).apply { topMargin = dp(10) })
        }
        for (e in tmp) cells.add(e!!)

        val mc = card()
        mc.addView(chipRow("协议", listOf("TCP", "UDP", "DNS"), protoChips, true) { i ->
            protoBits = protoBits xor (1 shl i); styleChips()
        })
        mc.addView(chipRow("延时分布", listOf("均匀", "高斯", "长尾"), dmChips, false) { i -> delayModel = i; styleChips() })
        mc.addView(chipRow("丢包方式", listOf("随机", "突发"), lmChips, false) { i -> lossModel = i; styleChips() })
        col.addView(mc, lp(-1, -2).apply { topMargin = dp(10) })
        styleChips()

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        sv.addView(col)
        root.addView(sv, lp(-1, 0, 1f))

        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (editId != null) {
            val del = Ui.button(this, "删除", false).apply { setTextColor(Pal.danger) }
            del.setOnClickListener { confirmDelete() }
            Ui.press(del)
            btns.addView(del, lp(0, dp(50), 1f))
        }
        val save = TextView(this).apply {
            gravity = Gravity.CENTER; textSize = 16f; text = "保存"
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Pal.startA, Pal.startB))
                .apply { cornerRadius = dp(16).toFloat() }
        }
        save.setOnClickListener { save() }
        Ui.press(save)
        btns.addView(save, lp(0, dp(50), 2f).apply { if (editId != null) leftMargin = dp(8) })
        root.addView(btns, lp(-1, -2).apply { topMargin = dp(8) })
        return root
    }

    private fun chipRow(title: String, names: List<String>, store: ArrayList<TextView>, multi: Boolean, onPick: (Int) -> Unit): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(Ui.text(this, title, 14f, Pal.text), lp(0, -2, 1f))
        for (i in names.indices) {
            val c = Ui.chip(this, names[i], false, true)
            c.setOnClickListener { onPick(i); Ui.pop(c) }
            store.add(c)
            row.addView(c, lp(-2, -2).apply { leftMargin = dp(6) })
        }
        row.setPadding(0, dp(6), 0, dp(6))
        return row
    }

    private fun styleChips() {
        for (i in protoChips.indices) Ui.style(this, protoChips[i], (protoBits and (1 shl i)) != 0)
        for (i in dmChips.indices) Ui.style(this, dmChips[i], i == delayModel)
        for (i in lmChips.indices) Ui.style(this, lmChips[i], i == lossModel)
    }

    private fun collect(id: String, name: String): Profile {
        val a = IntArray(14) { (cells[it].text.toString().toIntOrNull() ?: 0).coerceIn(0, 10_000_000) }
        a[6] = a[6].coerceAtMost(100); a[7] = a[7].coerceAtMost(100)
        return Profile.fromArray(id, name, a, protoBits, delayModel, lossModel)
    }

    private fun save() {
        val name = nameEdit.text.toString().trim().ifEmpty { "未命名" }
        val customs = Store.customs()
        val id = editId
        val p: Profile
        if (id != null) {
            p = collect(id, name)
            Store.saveCustoms(customs.map { if (it.id == id) p else it })
            if (Store.selectedId == id && State.running) State.shaper.setProfile(p)
        } else {
            p = collect("c_" + System.currentTimeMillis(), name)
            Store.saveCustoms(customs + p)
            Store.selectedId = p.id
            if (State.running) State.shaper.setProfile(p)
        }
        State.notifyChanged()
        finish()
    }

    private fun confirmDelete() {
        val id = editId ?: return
        AlertDialog.Builder(this, Ui.dlg()).setTitle("删除这个配置?")
            .setPositiveButton("删除") { _, _ ->
                Store.saveCustoms(Store.customs().filter { it.id != id })
                if (Store.selectedId == id) {
                    Store.selectedId = "loss100"
                    if (State.running) State.shaper.setProfile(Presets.all[0])
                }
                State.notifyChanged()
                finish()
            }.setNegativeButton("取消", null).show()
    }
}
