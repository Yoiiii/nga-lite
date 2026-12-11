package com.ngalite.app.util

object NgaEmotes {

    private const val SMILE_BASE = "https://img4.nga.178.com/ngabbs/post/smile/"

    val EMOTE_REGEX = Regex("""\[s:([^:\]]+)(?::([^\]]+))?\]""")

    private val AC_MAP = mapOf(
        "blink" to "ac0.png",
        "goodjob" to "ac1.png",
        "上" to "ac2.png",
        "中枪" to "ac3.png",
        "偷笑" to "ac4.png",
        "冷" to "ac5.png",
        "凌乱" to "ac6.png",
        "反对" to "ac7.png",
        "吓" to "ac8.png",
        "吻" to "ac9.png",
        "呆" to "ac10.png",
        "咦" to "ac11.png",
        "哦" to "ac12.png",
        "哭" to "ac13.png",
        "哭1" to "ac14.png",
        "哭笑" to "ac15.png",
        "喘" to "ac16.png",
        "心" to "ac17.png",
        "汗" to "ac18.png",
        "抓狂" to "ac19.png",
        "擦汗" to "ac20.png",
        "无语" to "ac21.png",
        "晕" to "ac22.png",
        "愁" to "ac23.png",
        "惊" to "ac24.png",
        "羞" to "ac25.png",
        "怒" to "ac26.png",
        "怕" to "ac27.png",
        "委屈" to "ac28.png",
        "喷" to "ac29.png",
        "瞎" to "ac30.png",
        "鄙视" to "ac31.png",
        "茶" to "ac32.png",
        "衰" to "ac33.png",
        "计划通" to "ac34.png",
        "赞同" to "ac35.png",
        "闪光" to "ac36.png",
        "黑枪" to "ac37.png",
        "花痴" to "ac38.png",
        "羡慕" to "ac39.png",
        "笑" to "ac40.png",
        "哼" to "ac41.png",
        "吻1" to "ac42.png",
        "晕1" to "ac43.png",
        "偷乐" to "ac44.png",
        "捂脸" to "ac45.png"
    )

    private val A2_MAP = mapOf(
        "goodjob" to "a2_02.png",
        "诶嘿" to "a2_05.png",
        "偷笑" to "a2_03.png",
        "怒" to "a2_04.png",
        "笑" to "a2_07.png",
        "那个…" to "a2_08.png",
        "哦嗬嗬嗬" to "a2_09.png",
        "舔" to "a2_10.png",
        "鬼脸" to "a2_14.png",
        "冷" to "a2_16.png",
        "大哭" to "a2_15.png",
        "哭" to "a2_17.png",
        "恨" to "a2_21.png",
        "中枪" to "a2_23.png",
        "囧" to "a2_24.png",
        "你看看你" to "a2_25.png",
        "doge" to "a2_27.png",
        "自戳双目" to "a2_28.png",
        "偷吃" to "a2_30.png",
        "冷漠" to "a2_31.png",
        "壁咚" to "a2_32.png",
        "不活了" to "a2_33.png",
        "不明觉厉" to "a2_36.png",
        "是在下输了" to "a2_51.png",
        "你为猴这么" to "a2_53.png",
        "干杯" to "a2_54.png",
        "干杯2" to "a2_55.png",
        "异议" to "a2_47.png",
        "认真" to "a2_48.png",
        "你已经死了" to "a2_45.png",
        "你这种人…" to "a2_49.png",
        "妮可妮可妮" to "a2_18.png",
        "惊" to "a2_19.png",
        "抢镜头" to "a2_52.png",
        "yes" to "a2_26.png",
        "有何贵干" to "a2_11.png",
        "病娇" to "a2_12.png",
        "lucky" to "a2_13.png",
        "poi" to "a2_20.png",
        "囧2" to "a2_22.png",
        "威吓" to "a2_42.png",
        "jojo立" to "a2_37.png",
        "jojo立2" to "a2_38.png",
        "jojo立3" to "a2_39.png",
        "jojo立4" to "a2_41.png",
        "jojo立5" to "a2_40.png"
    )

    private val PST_MAP = mapOf(
        "举手" to "pt00.png",
        "亲" to "pt01.png",
        "偷笑" to "pt02.png",
        "偷笑2" to "pt03.png",
        "偷笑3" to "pt04.png",
        "傻眼" to "pt05.png",
        "傻眼2" to "pt06.png",
        "兔子" to "pt07.png",
        "发光" to "pt08.png",
        "呆" to "pt09.png",
        "呆2" to "pt10.png",
        "呆3" to "pt11.png",
        "呕" to "pt12.png",
        "呵欠" to "pt13.png",
        "哭" to "pt14.png",
        "哭2" to "pt15.png",
        "哭3" to "pt16.png",
        "嘲笑" to "pt17.png",
        "基" to "pt18.png",
        "宅" to "pt19.png",
        "安慰" to "pt20.png",
        "幸福" to "pt21.png",
        "开心" to "pt22.png",
        "开心2" to "pt23.png",
        "开心3" to "pt24.png",
        "怀疑" to "pt25.png",
        "怒" to "pt26.png",
        "怒2" to "pt27.png",
        "怨" to "pt28.png",
        "惊吓" to "pt29.png",
        "惊吓2" to "pt30.png",
        "惊呆" to "pt31.png",
        "惊呆2" to "pt32.png",
        "惊呆3" to "pt33.png",
        "惨" to "pt34.png",
        "斜眼" to "pt35.png",
        "晕" to "pt36.png",
        "汗" to "pt37.png",
        "泪" to "pt38.png",
        "泪2" to "pt39.png",
        "泪3" to "pt40.png",
        "泪4" to "pt41.png",
        "满足" to "pt42.png",
        "满足2" to "pt43.png",
        "火星" to "pt44.png",
        "牙疼" to "pt45.png"
    )

    private val DT_MAP = mapOf(
        "ROLL" to "dt01.png",
        "上" to "dt02.png",
        "傲娇" to "dt03.png",
        "叉出去" to "dt04.png",
        "发光" to "dt05.png",
        "呵欠" to "dt06.png",
        "哭" to "dt07.png",
        "啃古头" to "dt08.png",
        "嘲笑" to "dt09.png",
        "心" to "dt10.png",
        "怒" to "dt11.png",
        "怒2" to "dt12.png",
        "怨" to "dt13.png",
        "惊" to "dt14.png",
        "惊2" to "dt15.png",
        "无语" to "dt16.png",
        "星星眼" to "dt17.png",
        "星星眼2" to "dt18.png",
        "晕" to "dt19.png",
        "注意" to "dt20.png",
        "注意2" to "dt21.png",
        "泪" to "dt22.png",
        "泪2" to "dt23.png",
        "烧" to "dt24.png",
        "笑" to "dt25.png",
        "笑2" to "dt26.png",
        "笑3" to "dt27.png",
        "脸红" to "dt28.png",
        "药" to "dt29.png",
        "衰" to "dt30.png",
        "鄙视" to "dt31.png",
        "闲" to "dt32.png",
        "黑脸" to "dt33.png"
    )

    private val PG_MAP = mapOf(
        "战斗力" to "pg01.png",
        "哈啤" to "pg02.png",
        "满分" to "pg03.png",
        "衰" to "pg04.png",
        "拒绝" to "pg05.png",
        "心" to "pg06.png",
        "严肃" to "pg07.png",
        "吃瓜" to "pg08.png",
        "嘣" to "pg09.png",
        "嘣2" to "pg10.png",
        "冻" to "pg11.png",
        "谢" to "pg12.png",
        "哭" to "pg13.png",
        "响指" to "pg14.png",
        "转身" to "pg15.png"
    )

    fun resolveUrl(pack: String, name: String): String? {
        val p = pack.lowercase()
        val file = when (p) {
            "ac" -> AC_MAP[name] ?: AC_MAP[name.lowercase()]
            "a2" -> A2_MAP[name] ?: A2_MAP[name.lowercase()]
            "pst" -> PST_MAP[name]
            "dt" -> DT_MAP[name]
            "pg" -> PG_MAP[name]
            else -> {
                // Classic numeric smileys: [s:1] .. [s:43]
                val num = pack.toIntOrNull()
                if (num != null && num in 1..43) "${num}.gif" else null
            }
        }
        return file?.let { "$SMILE_BASE$it" }
    }
}
