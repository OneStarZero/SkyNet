package com.onestar.weaknet.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.onestar.weaknet.data.Store

class AppPickActivity : Activity() {
    private class Item(val label: String, val pkg: String, val icon: Drawable)
    private class Holder(val check: ImageView, val icon: ImageView, val name: TextView, val pkg: TextView)

    private val all = ArrayList<Item>()
    private var shown: List<Item> = emptyList()
    private val selected = LinkedHashSet<String>()
    private var query = ""
    private var loaded = false
    private lateinit var adapter: Adapter
    private lateinit var countText: TextView
    private lateinit var allBtn: IconLabel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Ui.applyWindow(this)
        selected.addAll(Store.pkgList())
        setContentView(build())
        updateHeader()
        Thread {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = packageManager.queryIntentActivities(i, 0)
                .filter { it.activityInfo.packageName != packageName }
                .map { Item(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.loadIcon(packageManager)) }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
            runOnUiThread { all.clear(); all.addAll(list); loaded = true; applyFilter() }
        }.start()
    }

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun build(): View {
        val root = Ui.page(this)
        allBtn = Ui.action(this, Ui.TEXT, "全选").apply { setPadding(dp(10), dp(8), dp(10), dp(8)) }
        allBtn.setOnClickListener { toggleAll() }
        root.addView(Ui.header(this, "应用选择", allBtn))

        val search = EditText(this).apply {
            setSingleLine(true); textSize = Ui.B; hint = "搜索应用名或包名"
            setTextColor(Pal.text); setHintTextColor(Pal.sub)
            background = Ui.rect(this@AppPickActivity, Pal.input, Ui.BTN_R)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(e: Editable?) { query = e?.toString()?.trim() ?: ""; applyFilter() }
            })
        }
        root.addView(search, lp(-1, -2).apply { topMargin = dp(8) })

        countText = Ui.text(this, "", Ui.S, Pal.sub).apply { setPadding(dp(4), 0, 0, 0) }
        root.addView(countText, lp(-1, -2).apply { topMargin = dp(12); bottomMargin = dp(6) })

        adapter = Adapter()
        val card = Ui.card(this)
        val lv = ListView(this).apply {
            divider = null
            selector = ColorDrawable(Color.TRANSPARENT)
            this.adapter = this@AppPickActivity.adapter
            Ui.thin(this)
            setOnItemClickListener { _, _, pos, _ -> toggle(shown[pos].pkg) }
        }
        card.addView(lv, lp(-1, -1))
        root.addView(card, lp(-1, 0, 1f))
        return root
    }

    private fun toggle(pkg: String) {
        if (!selected.remove(pkg)) selected.add(pkg)
        persist()
    }

    private fun toggleAll() {
        val allOn = shown.isNotEmpty() && shown.all { it.pkg in selected }
        if (allOn) shown.forEach { selected.remove(it.pkg) } else shown.forEach { selected.add(it.pkg) }
        persist()
    }

    private fun persist() {
        Store.pkgs = selected.joinToString("|")
        updateHeader()
        adapter.notifyDataSetChanged()
    }

    private fun updateHeader() {
        countText.text = when {
            !loaded -> "正在读取应用"
            selected.isEmpty() -> "未选择,作用于全部应用"
            else -> "已选择 ${selected.size} 个应用"
        }
        allBtn.text = if (shown.isNotEmpty() && shown.all { it.pkg in selected }) "取消全选" else "全选"
    }

    private fun applyFilter() {
        val q = query.lowercase()
        shown = if (q.isEmpty()) all.toList() else all.filter { it.label.lowercase().contains(q) || it.pkg.lowercase().contains(q) }
        updateHeader()
        adapter.notifyDataSetChanged()
    }

    private inner class Adapter : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val row: LinearLayout
            val h: Holder
            if (convertView == null) {
                row = LinearLayout(this@AppPickActivity).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(8), dp(12), dp(8))
                }
                val icon = ImageView(this@AppPickActivity)
                val texts = LinearLayout(this@AppPickActivity).apply { orientation = LinearLayout.VERTICAL }
                val name = Ui.text(this@AppPickActivity, "", Ui.B, Pal.text).apply {
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                }
                val pkg = Ui.text(this@AppPickActivity, "", Ui.S, Pal.sub).apply {
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                }
                texts.addView(name); texts.addView(pkg)
                val check = Icons.view(this@AppPickActivity, Ic.CHECK, 20, Pal.accent)
                row.addView(icon, lp(dp(40), dp(40)).apply { rightMargin = dp(12) })
                row.addView(texts, lp(0, -2, 1f))
                row.addView(check, lp(dp(24), dp(24)))
                h = Holder(check, icon, name, pkg)
                row.tag = h
            } else {
                row = convertView as LinearLayout
                h = row.tag as Holder
            }
            val it = shown[position]
            val on = it.pkg in selected
            h.name.text = it.label
            h.pkg.text = it.pkg
            h.icon.setImageDrawable(it.icon)
            h.check.visibility = if (on) View.VISIBLE else View.INVISIBLE
            row.background = Ui.pressable(this@AppPickActivity, if (on) Pal.accentSoft else Color.TRANSPARENT, Pal.press, Ui.ROW_R)
            h.name.setTextColor(if (on) Pal.accent else Pal.text)
            return row
        }
    }
}
