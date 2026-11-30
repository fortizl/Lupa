package com.lupa.search

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

class SearchActivity : Activity() {

    private lateinit var searcher: Searcher
    private lateinit var input: EditText
    private lateinit var list: ListView
    private var results: List<Result> = emptyList()

    private fun px(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        searcher = Searcher(this)

        // Efecto cristal: desenfoca lo que hay detrás (Android 12+)
        if (Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val lp = window.attributes
            lp.blurBehindRadius = 60
            window.attributes = lp
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(0x33000000)
            setOnClickListener { finish() }
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(px(12), px(12), px(12), px(12))
            background = GradientDrawable().apply {
                setColor(0x66202030)
                setStroke(px(1), 0x55FFFFFF)
                cornerRadius = px(28).toFloat()
            }
            elevation = px(8).toFloat()
        }

        input = EditText(this).apply {
            hint = "Buscar en el móvil…"
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setTextColor(Color.WHITE)
            setHintTextColor(0xAAFFFFFF.toInt())
            textSize = 17f
            setPadding(px(16), px(12), px(16), px(12))
            background = GradientDrawable().apply {
                setColor(0x33FFFFFF)
                cornerRadius = px(16).toFloat()
            }
        }

        list = ListView(this).apply {
            divider = null
            visibility = View.GONE
            setOnItemClickListener { _, _, pos, _ -> open(pos) }
        }

        card.addView(input, LinearLayout.LayoutParams(-1, -2))
        card.addView(list, LinearLayout.LayoutParams(-1, px(380)).apply { topMargin = px(8) })
        root.addView(
            card,
            FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply {
                setMargins(px(12), px(48), px(12), 0)
            }
        )
        setContentView(root)

        list.adapter = Adapter()

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = refresh()
        })
        input.setOnEditorActionListener { _, _, _ ->
            if (results.isNotEmpty()) open(0)
            true
        }
        input.requestFocus()

        askPermissionsOnce()
    }

    private fun refresh() {
        results = searcher.search(input.text.toString())
        list.visibility = if (results.isEmpty()) View.GONE else View.VISIBLE
        (list.adapter as BaseAdapter).notifyDataSetChanged()
    }

    private fun open(pos: Int) {
        results.getOrNull(pos)?.open?.invoke()
        finish()
    }

    private fun askPermissionsOnce() {
        val perms = if (Build.VERSION.SDK_INT >= 33)
            arrayOf(
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        else arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_EXTERNAL_STORAGE)

        val missing = perms.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        val prefs = getSharedPreferences("lupa", Context.MODE_PRIVATE)
        if (missing.isNotEmpty() && !prefs.getBoolean("asked", false)) {
            prefs.edit().putBoolean("asked", true).apply()
            requestPermissions(missing.toTypedArray(), 1)
        }
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        refresh()
    }

    private inner class Adapter : BaseAdapter() {
        override fun getCount() = results.size
        override fun getItem(position: Int) = results[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val r = results[position]
            val row = LinearLayout(this@SearchActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(8), px(8), px(8), px(8))
            }
            val icon = ImageView(this@SearchActivity).apply {
                if (r.icon != null) setImageDrawable(r.icon) else {
                    setImageResource(android.R.drawable.ic_menu_search)
                    setColorFilter(Color.WHITE)
                }
            }
            row.addView(icon, LinearLayout.LayoutParams(px(40), px(40)))

            val texts = LinearLayout(this@SearchActivity).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(TextView(this@SearchActivity).apply {
                text = r.title; textSize = 16f; setTextColor(Color.WHITE); maxLines = 1
            })
            texts.addView(TextView(this@SearchActivity).apply {
                text = r.subtitle; textSize = 12f; setTextColor(0xAAFFFFFF.toInt())
            })
            row.addView(texts, LinearLayout.LayoutParams(-1, -2).apply { leftMargin = px(12) })
            return row
        }
    }
}
