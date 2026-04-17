package com.example.portfolioextractor

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class PortfolioAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isProcessing = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (isProcessing) return
        if (event?.packageName != "com.hexin.plat.android.CaitongSecurity") return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return

        val rootNode = rootInActiveWindow ?: return
        isProcessing = true

        val holdingsArray = mutableListOf<JSONObject>()

        try {
            findEtfNodes(rootNode, holdingsArray)

            if (holdingsArray.isNotEmpty()) {
                val holdingsData = JSONObject()
                holdingsData.put("date", SimpleDateFormat("yyyy-MM-dd").format(Date()))
                holdingsData.put("holdings", holdingsArray)
                sendDataViaEmail(holdingsData.toString())
            }

        } catch (e: Exception) {
            Log.e("PortfolioExtractor", "数据提取失败", e)
        } finally {
            rootNode.recycle()
            isProcessing = false
        }
    }

    private fun findEtfNodes(node: AccessibilityNodeInfo, result: MutableList<JSONObject>) {
        val text = node.text?.toString() ?: ""

        if (text.contains("ETF") && text.length < 20) {
            val etfData = extractEtfData(node)
            if (etfData != null) {
                result.add(etfData)
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findEtfNodes(child, result)
            child.recycle()
        }
    }

    private fun extractEtfData(nameNode: AccessibilityNodeInfo): JSONObject? {
        val etfName = nameNode.text.toString()
        var quantity: Int? = null
        var cost: Double? = null
        var price: Double? = null

        var parent = nameNode.parent
        var depth = 0
        while (parent != null && depth < 5) {
            val numbers = mutableListOf<String>()
            collectNumbers(parent, numbers)

            for (numStr in numbers) {
                val num = numStr.toDoubleOrNull() ?: continue
                when {
                    num > 100 && num == num.toInt().toDouble() -> {
                        if (quantity == null) quantity = num.toInt()
                    }
                    num < 100 -> {
                        if (cost == null) cost = num
                        else price = num
                    }
                }
            }

            if (quantity != null && cost != null && price != null) break
            parent = parent.parent
            depth++
        }

        return if (quantity != null && cost != null && price != null) {
            JSONObject().apply {
                put("name", etfName)
                put("quantity", quantity)
                put("cost", cost)
                put("price", price)
            }
        } else null
    }

    private fun collectNumbers(node: AccessibilityNodeInfo, numbers: MutableList<String>) {
        val text = node.text?.toString() ?: ""
        val regex = Regex("\\d+\\.?\\d*")
        regex.findAll(text).forEach { numbers.add(it.value) }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectNumbers(child, numbers)
            child.recycle()
        }
    }

    private fun sendDataViaEmail(jsonData: String) {
        val file = File(cacheDir, "portfolio_${System.currentTimeMillis()}.json")
        FileWriter(file).use { it.write(jsonData) }
        val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_EMAIL, arrayOf("378732700@qq.com"))
            putExtra(Intent.EXTRA_SUBJECT, "[第九代框架] 自动持仓数据")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "发送持仓数据"))
    }

    override fun onInterrupt() {
        isProcessing = false
        serviceScope.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}