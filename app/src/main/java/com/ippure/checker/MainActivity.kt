package com.ippure.checker

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var tvIp: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvRiskBadge: TextView
    private lateinit var tvScoreValue: TextView
    private lateinit var progressRisk: ProgressBar
    private lateinit var tvIpType: TextView
    private lateinit var tvBroadcast: TextView
    private lateinit var tvAsn: TextView
    private lateinit var tvOrg: TextView
    private lateinit var tvTimezone: TextView
    private lateinit var tvCheckedAt: TextView
    private lateinit var tvError: TextView
    private lateinit var tvRawJson: TextView
    private lateinit var btnRefresh: MaterialButton
    private lateinit var btnCopyIp: MaterialButton
    private lateinit var btnToggleJson: MaterialButton

    private var currentIp: String = ""
    private var jsonExpanded: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        swipeRefresh = findViewById(R.id.swipeRefresh)
        tvIp = findViewById(R.id.tvIp)
        tvLocation = findViewById(R.id.tvLocation)
        tvRiskBadge = findViewById(R.id.tvRiskBadge)
        tvScoreValue = findViewById(R.id.tvScoreValue)
        progressRisk = findViewById(R.id.progressRisk)
        tvIpType = findViewById(R.id.tvIpType)
        tvBroadcast = findViewById(R.id.tvBroadcast)
        tvAsn = findViewById(R.id.tvAsn)
        tvOrg = findViewById(R.id.tvOrg)
        tvTimezone = findViewById(R.id.tvTimezone)
        tvCheckedAt = findViewById(R.id.tvCheckedAt)
        tvError = findViewById(R.id.tvError)
        tvRawJson = findViewById(R.id.tvRawJson)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnCopyIp = findViewById(R.id.btnCopyIp)
        btnToggleJson = findViewById(R.id.btnToggleJson)

        swipeRefresh.setOnRefreshListener { loadIpPurity() }
        btnRefresh.setOnClickListener { loadIpPurity() }
        btnCopyIp.setOnClickListener { copyCurrentIp() }
        btnToggleJson.setOnClickListener { toggleRawJson() }

        loadIpPurity()
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }

    private fun loadIpPurity() {
        swipeRefresh.isRefreshing = true
        btnRefresh.isEnabled = false
        tvError.visibility = View.GONE

        executor.execute {
            val result = IpPureClient.fetch()
            mainHandler.post {
                swipeRefresh.isRefreshing = false
                btnRefresh.isEnabled = true
                result.fold(
                    onSuccess = { renderInfo(it) },
                    onFailure = { renderError(it) }
                )
            }
        }
    }

    private fun renderInfo(info: IpPureInfo) {
        currentIp = info.ip
        tvIp.text = info.ip

        val flag = countryCodeToFlag(info.countryCode)
        val locParts = listOf(info.countryCode, info.country, info.region, info.city)
            .filter { it.isNotBlank() }
            .distinct()
        tvLocation.text = if (locParts.isEmpty()) {
            "归属地未知"
        } else {
            "$flag ${locParts.joinToString(" · ")}".trim()
        }

        val score = info.fraudScore
        if (score != null) {
            val clamped = score.coerceIn(0, 100)
            tvScoreValue.text = "$clamped / 100"
            progressRisk.progress = clamped
            val (label, colorRes) = when {
                clamped <= 25 -> "安全纯净" to R.color.risk_low
                clamped <= 50 -> "轻度风险" to R.color.risk_medium
                clamped <= 70 -> "中度风险" to R.color.risk_high
                else -> "高度风险" to R.color.risk_critical
            }
            val color = ContextCompat.getColor(this, colorRes)
            tvRiskBadge.text = label
            tvRiskBadge.backgroundTintList = ColorStateList.valueOf(color)
            progressRisk.progressTintList = ColorStateList.valueOf(color)
        } else {
            tvScoreValue.text = "--"
            progressRisk.progress = 0
            val neutral = ContextCompat.getColor(this, R.color.text_secondary)
            tvRiskBadge.text = "无评分"
            tvRiskBadge.backgroundTintList = ColorStateList.valueOf(neutral)
            progressRisk.progressTintList = ColorStateList.valueOf(neutral)
        }

        tvIpType.text = when (info.isResidential) {
            true -> "住宅 IP (Residential)"
            false -> "机房 / 商业 IP (Datacenter)"
            null -> "未知"
        }

        tvBroadcast.text = when (info.isBroadcast) {
            true -> "广播 IP (Broadcast)"
            false -> "原生 IP (Native)"
            null -> "未知"
        }

        tvAsn.text = info.asn
        tvOrg.text = info.asOrganization
        tvTimezone.text = info.timezone

        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        tvCheckedAt.text = formatter.format(Date())
        tvRawJson.text = info.rawJson
    }

    private fun renderError(error: Throwable) {
        tvError.visibility = View.VISIBLE
        tvError.text = "检测失败：${error.message ?: "网络异常，请检查连接后重试"}"
    }

    private fun copyCurrentIp() {
        if (currentIp.isBlank() || currentIp == "--") {
            Toast.makeText(this, "暂无可复制的 IP", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Exit IP", currentIp))
        Toast.makeText(this, "已复制 IP：$currentIp", Toast.LENGTH_SHORT).show()
    }

    private fun toggleRawJson() {
        jsonExpanded = !jsonExpanded
        tvRawJson.visibility = if (jsonExpanded) View.VISIBLE else View.GONE
        btnToggleJson.text = if (jsonExpanded) "隐藏原始 JSON" else "查看原始 JSON"
    }

    private fun countryCodeToFlag(code: String): String {
        if (code.length != 2 || !code.all { it in 'A'..'Z' }) return ""
        val first = Character.codePointAt(code, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(code, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }
}
