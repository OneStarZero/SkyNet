package com.onestar.weaknet.ui

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView
import com.onestar.weaknet.data.Store

class AppPickActivity : Activity() {
    private class Item(val label: String, val pkg: String, val icon: Drawable)
    private class Holder(val cb: CheckBox, val icon: ImageView, val name: TextView, val pkg: TextView)

    private val all = ArrayList<Item>()
    private var shown: List<Item> = emptyList()
    private val selected = LinkedHashSet<String>()
    private var query = ""
    private lateinit var adapter: Adapter
    private lateinit var countText: TextView
    private lateinit var allBtn: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Ui.applyWindow(this)
        selected.addAll(Store.pkgList())
        setContentView(build())
        Thread {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = packageManager.queryIntentActivities(i, 0)
                .filter { it.activityInfo.packageName != packageName }
                .map { Item(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.loadIcon(packageManager)) }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
            runOnUiThread { all.clear(); all.addAll(list); applyFilter() }
        }.start()
    }

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    private fun build(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), Ui.statusBarHeight(this@AppPickActivity) + dp(8), dp(16), dp(8))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = Icons.view(this, Ic.BACK, 24, Pal.text).apply { setPadding(dp(2), dp(6), dp(10), dp(6)) }
        back.setOnClickListener { finish() }
        top.addView(back)
        top.addView(Ui.text(this, "应用选择", 20f, Pal.text, true).apply { setPadding(dp(12), 0, 0, 0) }, lp(0, -2, 1f))
        allBtn = Ui.text(this, "全选", 15f, Pal.accent, true)
        allBtn.setOnClickListener { toggleAll() }
        top.addView(allBtn)
        root.addView(top)

        val sw = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        sw.addView(Ui.text(this, "仅限制选中的应用", 16f, Pal.text, true), lp(0, -2, 1f))
        val s = Switch(this).apply {
            isChecked = Store.scopeOn
            setOnCheckedChangeListener { _, c -> Store.scopeOn = c }
        }
        sw.addView(s)
        root.addView(sw, lp(-1, -2).apply { topMargin = dp(14) })

        val search = EditText(this).apply {
            setSingleLine(true); textSize = 14f; hint = "搜索应用"
            setTextColor(Pal.text); setHintTextColor(Pal.sub)
            background = Ui.rect(this@AppPickActivity, Pal.input, 14, Pal.stroke)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(e: Editable?) { query = e?.toString()?.trim() ?: ""; applyFilter() }
            })
        }
        root.addView(search, lp(-1, -2).apply { topMargin = dp(10) })

        countText = Ui.text(this, "", 12f, Pal.accent, true)
        root.addView(countText, lp(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(4) })

        adapter = Adapter()
        val lv = ListView(this).apply {
            divider = null
            this.adapter = this@AppPickActivity.adapter
            setOnItemClickListener { _, _, pos, _ -> toggle(shown[pos].pkg) }
        }
        root.addView(lv, lp(-1, 0, 1f))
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
        countText.text = "已选择 ${selected.size} 个应用"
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
                    setPadding(0, dp(8), 0, dp(8))
                }
                val cb = CheckBox(this@AppPickActivity).apply {
                    isClickable = false; isFocusable = false
                    buttonTintList = ColorStateList.valueOf(Pal.accent)
                }
                val icon = ImageView(this@AppPickActivity)
                val texts = LinearLayout(this@AppPickActivity).apply { orientation = LinearLayout.VERTICAL }
                val name = Ui.text(this@AppPickActivity, "", 15f, Pal.text, true).apply { maxLines = 1 }
                val pkg = Ui.text(this@AppPickActivity, "", 12f, Pal.sub).apply { maxLines = 1 }
                texts.addView(name); texts.addView(pkg)
                row.addView(cb)
                row.addView(icon, lp(dp(40), dp(40)).apply { leftMargin = dp(8); rightMargin = dp(12) })
                row.addView(texts, lp(0, -2, 1f))
                h = Holder(cb, icon, name, pkg)
                row.tag = h
            } else {
                row = convertView as LinearLayout
                h = row.tag as Holder
            }
            val it = shown[position]
            h.name.text = it.label
            h.pkg.text = it.pkg
            h.icon.setImageDrawable(it.icon)
            h.cb.isChecked = it.pkg in selected
            return row
        }
    }
}
