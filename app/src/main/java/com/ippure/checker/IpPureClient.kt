package com.ippure.checker

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class IpPureInfo(
    val ip: String,
    val fraudScore: Int?,
    val isResidential: Boolean?,
    val isBroadcast: Boolean?,
    val asn: String,
    val asOrganization: String,
    val countryCode: String,
    val country: String,
    val region: String,
    val city: String,
    val timezone: String,
    val rawJson: String
)

object IpPureClient {
    const val ENDPOINT = "https://my.ippure.com/v1/info"

    fun fetch(): Result<IpPureInfo> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "IPPureChecker-Android/1.0")
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()

            if (statusCode !in 200..299) {
                return Result.failure(
                    IllegalStateException("请求失败 (HTTP $statusCode)，当前出口可能触发了风控拦截")
                )
            }

            val trimmed = body.trim()
            if (!trimmed.startsWith("{")) {
                return Result.failure(
                    IllegalStateException("返回内容非 JSON，当前出口可能被 Cloudflare 拦截")
                )
            }

            val json = JSONObject(trimmed)
            val info = IpPureInfo(
                ip = json.optString("ip").ifBlank { json.optString("address", "--") },
                fraudScore = json.optIntOrNull("fraudScore")
                    ?: json.optIntOrNull("riskScore"),
                isResidential = json.optBooleanOrNull("isResidential")
                    ?: json.optBooleanOrNull("residential"),
                isBroadcast = json.optBooleanOrNull("isBroadcast")
                    ?: json.optBooleanOrNull("broadcast"),
                asn = json.optAnyString("asn"),
                asOrganization = json.optString("asOrganization")
                    .ifBlank { json.optString("organization") }
                    .ifBlank { json.optString("isp", "--") },
                countryCode = json.optString("countryCode", "").uppercase(),
                country = json.optString("country", ""),
                region = json.optString("region")
                    .ifBlank { json.optString("regionName", "") },
                city = json.optString("city", ""),
                timezone = json.optString("timezone", "--"),
                rawJson = json.toString(2)
            )
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Number -> value.toInt()
            is String -> value.toDoubleOrNull()?.toInt()
            else -> null
        }
    }

    private fun JSONObject.optBooleanOrNull(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Boolean -> value
            is String -> value.equals("true", ignoreCase = true)
            is Number -> value.toInt() != 0
            else -> null
        }
    }

    private fun JSONObject.optAnyString(key: String): String {
        if (!has(key) || isNull(key)) return "--"
        val text = opt(key)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return "--"
        return if (text.all { it.isDigit() }) "AS$text" else text
    }
}
