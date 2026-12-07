package com.cjajk.parcelhub.data

import java.util.regex.Pattern

/**
 * 解析结果。
 * record 为 null 时，reason 说明失败原因，便于"未识别短信"补录入口展示。
 */
data class SmsParseResult(
    val record: PackageRecord?,
    val code: String = "",
    val station: String = "",
    val carrier: String = "",
    val tailNo: String = "",
    val strategy: String = "",
    val reason: String = ""
)

object SmsParser {

    // 强关键词：后面紧跟的就是取件码
    private val PICKUP_WORDS = listOf(
        "取件码", "取货码", "取件号", "取货号", "取件编号", "取货编号",
        "提货码", "领取码", "领取凭证", "取件密码", "取货密码", "出库码"
    )

    // 弱关键词：需要配合"像码"的校验才敢用
    private val SOFT_WORDS = listOf("凭", "出示", "密码")

    private val stationKeywords = listOf(
        "菜鸟驿站", "快递超市", "妈妈驿站", "驿收发", "日日顺", "兔喜生活",
        "兔喜", "丰巢", "智能柜", "快递柜", "快递站", "服务站", "服务点",
        "代收点", "代办点", "驿站", "便利店", "收发室", "门卫室"
    )

    private val carrierMap = listOf(
        "顺丰速运" to "顺丰速运",
        "顺丰" to "顺丰速运",
        "中通" to "中通快递",
        "圆通" to "圆通速递",
        "韵达" to "韵达快递",
        "申通" to "申通快递",
        "百世" to "百世快递",
        "极兔" to "极兔速递",
        "京东" to "京东物流",
        "中国邮政" to "邮政快递",
        "邮政" to "邮政快递",
        "德邦" to "德邦快递",
        "丹鸟" to "丹鸟",
        "菜鸟" to "菜鸟驿站",
        "丰巢" to "丰巢柜",
        "妈妈驿站" to "妈妈驿站",
        "多多买菜" to "多多买菜",
        "多多" to "拼多多",
        "兔喜" to "兔喜快递",
        "安能" to "安能物流",
        "宅急送" to "宅急送"
    )

    // 长的关键词优先，避免"菜鸟"之类的短词抢先命中
    private val carrierSorted = carrierMap.sortedByDescending { it.first.length }

    // 关键词后面紧跟的码：允许 "取件码C5-1227" / "取件码：6-3-2048"
    private val strongCodePattern = Pattern.compile(
        "(?:" + PICKUP_WORDS.joinToString("|") + ")\\s*(?:为|是|:|：|就是|如下)?\\s*([A-Za-z0-9][A-Za-z0-9\\-]{2,19})"
    )

    private val softCodePattern = Pattern.compile(
        "(?:" + SOFT_WORDS.joinToString("|") + ")\\s*(?:为|是|:|：|就是)?\\s*([A-Za-z0-9][A-Za-z0-9\\-]{2,19})"
    )

    // 兜底：任意位置的三段码（中文紧贴数字时 \b 会失效，这里用前后断言）
    private val threeSegPattern = Pattern.compile(
        "(?<![0-9A-Za-z])([A-Za-z]{0,2}\\d{1,4}-[A-Za-z]{0,2}\\d{1,4}-[A-Za-z0-9]{1,8})(?![0-9A-Za-z])"
    )

    private val emsPattern = Pattern.compile("(?<![A-Za-z])EMS(?![A-Za-z])")

    // 尾号（手机号后四位），用于区分"同码不同包裹"
    private val tailPattern = Pattern.compile(
        "(?:尾号|手机尾号|手机后四位|后四位|预留手机号)\\s*(?:为|是|:|：)?\\s*(\\d{4,6})"
    )

    // "您的包裹已到 XX" / "已存放至 XX"
    private val arrivalPattern = Pattern.compile(
        "(?:已到达|已经到达|已送达|已送至|已存放至|已放至|已放入|已投递至|已入柜|已存入|已到|到达|存放在)" +
                "\\s*([^，。；！？,.;!?\\n]{2,26})"
    )

    // "到 XX 取"（多多代收点这类句式）
    private val toPickPattern = Pattern.compile(
        "到([^，。；！？,.;!?\\n]{2,26}?)取"
    )

    private val STATION_SUFFIX_STOP = listOf(
        "请", "取件", "取货", "领取", "超时", "联系", "电话", "营业", "地址", "短信", "凭"
    )

    private val phonePattern = Pattern.compile("^1\\d{10}$")
    private val datePattern = Pattern.compile("^\\d{1,4}-\\d{1,2}-\\d{1,2}$")

    fun parse(sender: String?, body: String): PackageRecord? = parseDetailed(sender, body).record

    fun parseDetailed(sender: String?, body: String): SmsParseResult {
        val text = normalize(body)
        if (text.length < 6) return SmsParseResult(null, reason = "内容过短")

        val carrier = detectCarrier(text) ?: ""
        val looksExpress = carrier.isNotBlank() ||
                text.contains("取件") || text.contains("取货") ||
                text.contains("快递") || text.contains("包裹") ||
                text.contains("快件") || text.contains("代收") ||
                stationKeywords.any { text.contains(it) }
        if (!looksExpress) return SmsParseResult(null, carrier = carrier, reason = "不是快递短信")

        // 去掉空白后再匹配，兼容 "1 - 2 - 3056" 这类带空格的码
        val compact = text.replace(" ", "").replace("\t", "").replace("\u00A0", "")
        val picked = pickCode(compact)
            ?: return SmsParseResult(null, carrier = carrier, reason = "没找到取件码")

        val tailNo = tailPattern.matcher(compact).let { if (it.find()) (it.group(1) ?: "") else "" }
        val station = detectStation(text)

        val record = PackageRecord(
            code = picked.first,
            station = station,
            carrier = carrier,
            tailNo = tailNo,
            rawSms = "[${sender ?: "未知"}] ${text.take(120)}"
        )
        return SmsParseResult(
            record = record,
            code = picked.first,
            station = station,
            carrier = carrier,
            tailNo = tailNo,
            strategy = picked.second,
            reason = ""
        )
    }

    /** 全角转半角、统一空白 */
    private fun normalize(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            var c = ch
            if (c.code in 0xFF01..0xFF5E) c = (c.code - 0xFEE0).toChar()
            if (c == '\u3000') c = ' '
            if (c == '\r') c = '\n'
            sb.append(c)
        }
        return sb.toString()
    }

    private fun pickCode(compact: String): Pair<String, String>? {
        val strong = strongCodePattern.matcher(compact)
        while (strong.find()) {
            val t = sanitize(strong.group(1) ?: "")
            if (looksLikeCode(t)) return t to "keyword"
        }
        val soft = softCodePattern.matcher(compact)
        while (soft.find()) {
            val t = sanitize(soft.group(1) ?: "")
            if (looksLikeCode(t)) return t to "soft-keyword"
        }
        val seg = threeSegPattern.matcher(compact)
        var best = ""
        while (seg.find()) {
            val t = sanitize(seg.group(1) ?: "")
            if (looksLikeCode(t) && t.count { it.isDigit() } > best.count { it.isDigit() }) best = t
        }
        if (best.isNotEmpty()) return best to "pattern"
        return null
    }

    private fun sanitize(raw: String): String = raw.trim().trim('-', '—', '_', '.', ':', '：')

    private fun looksLikeCode(t: String): Boolean {
        if (t.length !in 3..20) return false
        if (t.count { it.isDigit() } < 3) return false
        if (phonePattern.matcher(t).matches()) return false
        if (datePattern.matcher(t).matches()) return false
        if (t.all { it.isDigit() } && t.length > 12) return false
        if (t.contains('.') || t.contains('/') || t.contains('@') || t.contains("http")) return false
        return true
    }

    private fun detectCarrier(text: String): String? {
        // 1. 先看【】签名，签名里写的最准
        val sign = Pattern.compile("【([^】]{1,20})】").matcher(text)
        val signs = mutableListOf<String>()
        while (sign.find()) signs.add(sign.group(1) ?: "")
        for (src in signs) {
            carrierSorted.forEach { (key, name) ->
                if (src.contains(key, ignoreCase = true)) return name
            }
        }
        // 2. 全文短缩写（词边界，避免 items 命中 EMS）
        if (emsPattern.matcher(text).find()) return "EMS"
        // 3. 全文中文关键词
        carrierSorted.forEach { (key, name) ->
            if (key != "EMS" && text.contains(key)) return name
        }
        return null
    }

    /**
     * 站点抽取：
     * 1) "已到 / 已存放至 XX" 这类明确句式；
     * 2) "到 XX 取"；
     * 3) 关键词回扫：前面最多 10 个字 + 关键词 + 后面少量后缀。
     * 都没有就返回空串，宁可空着也不再截出半句垃圾。
     */
    private fun detectStation(text: String): String {
        val t = text.replace('\n', ' ')
        arrivalPattern.matcher(t).let { m ->
            if (m.find()) {
                val s = cleanStation(m.group(1) ?: "")
                if (s.length in 2..24) return s
            }
        }
        toPickPattern.matcher(t).let { m ->
            if (m.find()) {
                val s = cleanStation(m.group(1) ?: "")
                if (s.length in 2..24) return s
            }
        }

        var best = ""
        stationKeywords.forEach { kw ->
            var idx = t.indexOf(kw)
            while (idx >= 0) {
                val cand = buildAround(t, idx, kw.length)
                if (cand.length > best.length && cand.length in 2..24) best = cand
                idx = t.indexOf(kw, idx + 1)
            }
        }
        return best
    }

    private fun buildAround(t: String, idx: Int, len: Int): String {
        val prefix = StringBuilder()
        var i = idx - 1
        var steps = 0
        while (i >= 0 && steps < 10) {
            val c = t[i]
            if (c == ' ' || c.isStationStop() || c.isPrefixStop()) break
            prefix.insert(0, c)
            i--
            steps++
        }
        val suffix = StringBuilder()
        var j = idx + len
        var k = 0
        while (j < t.length && k < 8) {
            val c = t[j]
            if (c == ' ' || c.isStationStop()) break
            val rest = t.substring(j)
            if (STATION_SUFFIX_STOP.any { rest.startsWith(it) }) break
            suffix.append(c)
            j++
            k++
        }
        return cleanStation(prefix.toString() + t.substring(idx, idx + len) + suffix.toString())
    }

    private fun Char.isStationStop(): Boolean =
        this in "，。；！？、,.;:：!?()（）【】[]\"“”'‘’·—…"

    /** 站点名前缀走到这些字就停：到/在/已/放/存/的…… */
    private fun Char.isPrefixStop(): Boolean =
        this in "到至在请的已为该本是和与及从于往去把将给存放达了"

    private fun cleanStation(raw: String): String {
        var s = raw.replace('\n', ' ').trim()
        s = s.trim('，', '。', '；', '！', '：', ',', '.', ';', '!', ':', ' ', '、')
        s = s.removePrefix("达").removePrefix("了").removePrefix("至").removePrefix("于").trim()
        val cuts = listOf("取件", "取货", "领取", "请", "凭", "联系", "电话", "尾号", "营业", "超时", "短信")
        cuts.forEach { sep ->
            val i = s.indexOf(sep)
            if (i > 0) s = s.substring(0, i)
        }
        s = s.trim('，', '。', '；', '！', '：', ',', '.', ';', '!', ':', ' ', '、')
        return if (s.length > 24) s.take(24) else s
    }
}
