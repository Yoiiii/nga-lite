package com.ngalite.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.ngalite.app.data.model.ForumBoard
import com.ngalite.app.data.model.NgaAccount
import com.ngalite.app.ui.theme.NgaStyleMode
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("ngalite_prefs", Context.MODE_PRIVATE)

    fun getStyleMode(): NgaStyleMode {
        val raw = prefs.getString(KEY_STYLE, NgaStyleMode.EDITORIAL.name)
        return runCatching { NgaStyleMode.valueOf(raw ?: "") }.getOrDefault(NgaStyleMode.EDITORIAL)
    }

    fun setStyleMode(mode: NgaStyleMode) {
        prefs.edit().putString(KEY_STYLE, mode.name).apply()
    }

    fun getBaseDomain(): String =
        prefs.getString(KEY_DOMAIN, "https://bbs.nga.cn") ?: "https://bbs.nga.cn"

    fun setBaseDomain(domain: String) {
        prefs.edit().putString(KEY_DOMAIN, domain).apply()
    }

    fun getAccounts(): List<NgaAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NgaAccount(
                    uid = o.optString("uid"),
                    cid = o.optString("cid"),
                    username = o.optString("username", "UID ${o.optString("uid")}"),
                    avatarUrl = o.optString("avatarUrl", ""),
                    reputation = o.optString("reputation", "-"),
                    moneyText = o.optString("moneyText", "-"),
                    rvrc = o.optString("rvrc", "-")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAccounts(accounts: List<NgaAccount>) {
        val arr = JSONArray()
        accounts.forEach { a ->
            arr.put(JSONObject().apply {
                put("uid", a.uid)
                put("cid", a.cid)
                put("username", a.username)
                put("avatarUrl", a.avatarUrl)
                put("reputation", a.reputation)
                put("moneyText", a.moneyText)
                put("rvrc", a.rvrc)
            })
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    fun getActiveUid(): String? = prefs.getString(KEY_ACTIVE_UID, null)

    fun setActiveUid(uid: String?) {
        prefs.edit().putString(KEY_ACTIVE_UID, uid).apply()
    }

    fun getActiveAccount(): NgaAccount? {
        val uid = getActiveUid() ?: return getAccounts().firstOrNull()
        return getAccounts().firstOrNull { it.uid == uid } ?: getAccounts().firstOrNull()
    }

    fun upsertAccount(account: NgaAccount) {
        val list = getAccounts().toMutableList()
        val idx = list.indexOfFirst { it.uid == account.uid }
        if (idx >= 0) list[idx] = account else list.add(0, account)
        saveAccounts(list)
        setActiveUid(account.uid)
    }

    fun removeAccount(uid: String) {
        val list = getAccounts().filterNot { it.uid == uid }
        saveAccounts(list)
        if (getActiveUid() == uid) {
            setActiveUid(list.firstOrNull()?.uid)
        }
    }

    fun getBlockKeywords(): List<String> {
        val raw = prefs.getString(KEY_BLOCK_WORDS, null) ?: return emptyList()
        return raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun setBlockKeywords(words: List<String>) {
        prefs.edit().putString(KEY_BLOCK_WORDS, words.joinToString("\n")).apply()
    }

    fun getForums(): List<ForumBoard> {
        val raw = prefs.getString(KEY_FORUMS, null) ?: return DEFAULT_FORUMS
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ForumBoard(
                    fid = o.getInt("fid"),
                    name = o.getString("name"),
                    subtitle = o.optString("subtitle", "FID ${o.getInt("fid")}"),
                    code = o.optString("code", o.getString("name").take(1)),
                    isPinned = o.optBoolean("isPinned", false)
                )
            }
        }.getOrDefault(DEFAULT_FORUMS)
    }

    fun saveForums(forums: List<ForumBoard>) {
        val arr = JSONArray()
        forums.forEach { f ->
            arr.put(JSONObject().apply {
                put("fid", f.fid)
                put("name", f.name)
                put("subtitle", f.subtitle)
                put("code", f.code)
                put("isPinned", f.isPinned)
            })
        }
        prefs.edit().putString(KEY_FORUMS, arr.toString()).apply()
    }

    fun getGuestJs(): String? = prefs.getString(KEY_GUEST_JS, null)

    fun setGuestJs(value: String?) {
        prefs.edit().putString(KEY_GUEST_JS, value).apply()
    }

    companion object {
        private const val KEY_STYLE = "style_mode"
        private const val KEY_DOMAIN = "base_domain"
        private const val KEY_ACCOUNTS = "accounts_json"
        private const val KEY_ACTIVE_UID = "active_uid"
        private const val KEY_BLOCK_WORDS = "block_keywords"
        private const val KEY_FORUMS = "forums_json"
        private const val KEY_GUEST_JS = "guest_js"

        val DEFAULT_FORUMS = listOf(
            ForumBoard(-7, "网事杂谈", "晴风村 · 日常热议", "杂", true),
            ForumBoard(7, "艾泽拉斯议事厅", "魔兽世界综合讨论", "艾", true),
            ForumBoard(334, "硬件配置", "装机 · 显卡 · 外设", "硬", true),
            ForumBoard(-447601, "二次元国家地理", "动画 · 漫画 · 轻小说", "漫", true),
            ForumBoard(414, "游戏综合讨论", "单机 · 主机 · Steam", "游", false),
            ForumBoard(436, "消费电子", "手机 · 数码 · 摄影", "数", false),
            ForumBoard(485, "美食与咖啡", "下厨 · 手冲 · 探店", "食", false),
            ForumBoard(650, "原神", "提瓦特综合讨论", "原", false),
            ForumBoard(808, "崩坏：星穹铁道", "星铁攻略与讨论", "铁", false),
            ForumBoard(-343809, "汽车交流", "新能源 · 燃油 · 评测", "车", false),
            ForumBoard(428, "手机游戏", "手游综合讨论", "手", false),
            ForumBoard(-152678, "英雄联盟", "赛事 · 攻略 · 讨论", "盟", false)
        )
    }
}
