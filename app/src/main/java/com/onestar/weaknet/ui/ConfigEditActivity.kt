package com.onestar.weaknet.ui

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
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
        setContentView(build(base))
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    private fun input(value: String, number: Boolean): EditText = EditText(this).apply {
        setSingleLine(true)
        textSize = Ui.B
        setTextColor(Pal.text); setHintTextColor(Pal.sub)
        background = Ui.rect(this@ConfigEditActivity, Pal.input, Ui.ROW_R)
        setPadding(dp(10), dp(8), dp(10), dp(8))
        gravity = Gravity.END
        if (number) {
            inputType = InputType.TYPE_CLASS_NUMBER
            typeface = Typeface.MONOSPACE
            hint = "0"
        }
        setText(value)
    }

    private fun group(title: String, vararg rows: View): LinearLayout {
        val g = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        g.addView(Ui.groupTitle(this, title))
        val card = Ui.card(this)
        for (r in rows) card.addView(r)
        g.addView(card)
        return g
    }

    private fun chip(label: String, onClick: () -> Unit): TextView = Ui.text(this, label, Ui.S, Pal.sub, true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(7), dp(12), dp(7))
        setOnClickListener { onClick() }
    }

    private fun chipRow(title: String, names: List<String>, store: ArrayList<TextView>, onPick: (Int) -> Unit): RowView {
        val box = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in names.indices) {
            val c = chip(names[i]) { onPick(i) }
            store.add(c)
            box.addView(c, lp(-2, -2).apply { leftMargin = if (i == 0) 0 else dp(6) })
        }
        return RowView(this, title, null, null, box)
    }

    private fun styleChips() {
        fun paint(t: TextView, on: Boolean) {
            t.setTextColor(if (on) Pal.accent else Pal.sub)
            t.background = Ui.rect(this, if (on) Pal.accentSoft else Pal.input, Ui.ROW_R)
        }
        for (i in protoChips.indices) paint(protoChips[i], (protoBits and (1 shl i)) != 0)
        for (i in dmChips.indices) paint(dmChips[i], i == delayModel)
        for (i in lmChips.indices) paint(lmChips[i], i == lossModel)
    }

    private fun build(base: Profile?): View {
        val a = base?.toArray() ?: IntArray(14)
        protoBits = base?.protocol ?: 15
        delayModel = base?.delayModel ?: 0
        lossModel = base?.lossModel ?: 0

        val root = Ui.page(this)
        var del: View? = null
        if (editId != null) {
            del = Ui.action(this, Ui.DANGER, "删除配置", Ic.TRASH)
            del.setOnClickListener { confirmDelete() }
        }
        root.addView(Ui.header(this, if (editId != null) "编辑配置" else "新建配置", del))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val name = when {
            editId != null -> base?.name ?: ""
            base != null -> base.name + " 副本"
            else -> ""
        }
        nameEdit = input(name, false).apply { hint = "未命名" }
        col.addView(group("名称", RowView(this, "配置名称", null, null, nameEdit.also { it.minWidth = dp(160) })))

        val items = listOf(
            1 to "延时 (ms)", 2 to "抖动 (ms)", 0 to "带宽 (kbps)", 3 to "随机丢包 (%)",
            4 to "放行时长 (ms)", 5 to "丢包时长 (ms)", 6 to "突发发送 (ms)"
        )
        val tmp = arrayOfNulls<EditText>(14)
        for (k in 0..1) {
            val rows = ArrayList<View>()
            for ((r, label) in items) {
                val v = a[r * 2 + k]
                val e = input(if (v == 0) "" else v.toString(), true).apply { minWidth = dp(104) }
                tmp[r * 2 + k] = e
                rows.add(RowView(this, label, null, null, e))
            }
            col.addView(group(if (k == 0) "上行" else "下行", *rows.toTypedArray()), lp(-1, -2).apply { topMargin = dp(16) })
        }
        for (e in tmp) cells.add(e!!)

        col.addView(group("高级",
            chipRow("协议", listOf("TCP", "UDP", "DNS"), protoChips) { i -> protoBits = protoBits xor (1 shl i); styleChips() },
            chipRow("延时分布", listOf("均匀", "高斯", "长尾"), dmChips) { i -> delayModel = i; styleChips() },
            chipRow("丢包方式", listOf("随机", "突发"), lmChips) { i -> lossModel = i; styleChips() }
        ), lp(-1, -2).apply { topMargin = dp(16) })
        styleChips()

        val sv = ScrollView(this).apply { Ui.thin(this); addView(col) }
        root.addView(sv, lp(-1, 0, 1f).apply { topMargin = dp(8) })

        val save = Ui.action(this, Ui.PRIMARY, "保存配置", Ic.CHECK)
        save.setOnClickListener { save() }
        root.addView(save, lp(-1, dp(52)).apply { topMargin = dp(12) })
        return root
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
