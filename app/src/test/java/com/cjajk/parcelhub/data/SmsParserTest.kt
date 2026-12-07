package com.cjajk.parcelhub.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 短信解析回归测试。
 * 每条用例都来自真实短信格式（恩施本地驿站 / 快递柜 / 各平台），
 * 改解析规则后必须先跑通这里，避免"改一处坏一片"。
 */
class SmsParserTest {

    private fun parse(body: String, sender: String? = "10690000") = SmsParser.parseDetailed(sender, body)

    @Test
    fun cainiao_standard() {
        val r = parse("【菜鸟驿站】取件码 6-3-2048，您的包裹已到恩施学院菜鸟驿站，请及时取件。")
        assertEquals("6-3-2048", r.code)
        assertEquals("恩施学院菜鸟驿站", r.station)
        assertEquals("菜鸟驿站", r.carrier)
    }

    @Test
    fun cainiao_code_after_station() {
        val r = parse("【菜鸟驿站】您的包裹已到恩施学院菜鸟驿站，取件码为6-3-2048，请及时取件。")
        assertEquals("6-3-2048", r.code)
        assertEquals("恩施学院菜鸟驿站", r.station)
    }

    @Test
    fun cainiao_quhuoma() {
        val r = parse("【菜鸟驿站】您的包裹已到恩施学院菜鸟驿站，取货码 8-2-1102，请当日领取。")
        assertEquals("8-2-1102", r.code)
    }

    @Test
    fun fengchao_eight_digits() {
        val r = parse("【丰巢】您的快件已入柜，取件码：88563215，取件地址：恩施学院南门丰巢柜。")
        assertEquals("88563215", r.code)
        assertEquals("恩施学院南门丰巢柜", r.station)
    }

    @Test
    fun sf_locker() {
        val r = parse("【顺丰速运】您的快件已存放至丰巢智能柜，取件码：A1B2C3，请及时取出。")
        assertEquals("A1B2C3", r.code)
        assertEquals("丰巢智能柜", r.station)
        assertEquals("顺丰速运", r.carrier)
    }

    @Test
    fun zhongtong_service_station() {
        val r = parse("【中通快递】您的快递已到达恩施学院中通服务站，请凭取件码 2-4-6688 领取。")
        assertEquals("2-4-6688", r.code)
        assertEquals("恩施学院中通服务站", r.station)
    }

    @Test
    fun youzheng_daibandian() {
        val r = parse("【中国邮政】您的包裹已到恩施邮政代办点，凭6-3-2109领取。")
        assertEquals("6-3-2109", r.code)
        assertEquals("恩施邮政代办点", r.station)
    }

    @Test
    fun jd_store() {
        val r = parse("【京东快递】您的包裹已到达京东快递恩施学院店，取件码9-2-1234，请及时领取。")
        assertEquals("9-2-1234", r.code)
        assertEquals("京东快递恩施学院店", r.station)
        assertEquals("京东物流", r.carrier)
    }

    @Test
    fun pdd_daishoudian_with_tail() {
        val r = parse("【多多代收点】凭5-3-39539到恩施学院食堂北侧取尾号9539包裹")
        assertEquals("5-3-39539", r.code)
        assertEquals("恩施学院食堂北侧", r.station)
        assertEquals("9539", r.tailNo)
        assertEquals("拼多多", r.carrier)
    }

    @Test
    fun tuxi_supermarket() {
        val r = parse("【兔喜快递超市】取件码：2-4-6688，请到店取件。")
        assertEquals("2-4-6688", r.code)
        assertEquals("兔喜快递超市", r.station)
    }

    @Test
    fun code_with_spaces() {
        val r = parse("【菜鸟驿站】取件码 1 - 2 - 3056，请到驿站取件。")
        assertEquals("1-2-3056", r.code)
    }

    @Test
    fun code_bianhao() {
        val r = parse("【菜鸟驿站】您的包裹已到恩施学院菜鸟驿站，取件编号 2-1-8899，请尽快领取。")
        assertEquals("2-1-8899", r.code)
        assertEquals("恩施学院菜鸟驿站", r.station)
    }

    @Test
    fun full_width_digits() {
        val r = parse("【菜鸟驿站】取件码：６-３-２０４８，请及时取件。")
        assertEquals("6-3-2048", r.code)
    }

    @Test
    fun multiple_codes_takes_pickup_code() {
        val r = parse("【菜鸟驿站】取件码6-3-2048，货架码5-3-39539，尾号9539。")
        assertEquals("6-3-2048", r.code)
        assertEquals("9539", r.tailNo)
    }

    @Test
    fun locker_without_keyword() {
        val r = parse("您的快递已放在恩施学院西门快递柜，取件码A-12-345，请及时取件。")
        assertEquals("A-12-345", r.code)
        assertEquals("恩施学院西门快递柜", r.station)
    }

    @Test
    fun phone_number_is_not_code() {
        val r = parse("【菜鸟驿站】您的包裹已到恩施学院菜鸟驿站，取件码 13800138000，请及时取件。")
        assertNull(r.record)
    }

    @Test
    fun no_code_sms_is_null_with_reason() {
        val r = parse("【菜鸟驿站】您的包裹已到恩施学院菜鸟驿站，请凭短信到店取件。")
        assertNull(r.record)
        assertEquals("没找到取件码", r.reason)
    }

    @Test
    fun marketing_sms_is_null() {
        val r = parse("【京东】您的快递已送达，点击 t.cn/abc1234 查看，回T退订。")
        assertNull(r.record)
    }

    @Test
    fun login_code_sms_is_null() {
        val r = parse("【京东快递】您正在进行登录，验证码 8842，请勿泄露。")
        assertNull(r.record)
    }

    @Test
    fun non_express_sms_is_null() {
        val r = parse("【中国移动】您本月话费余额 25.60 元，感谢使用。")
        assertNull(r.record)
        assertEquals("不是快递短信", r.reason)
    }

    @Test
    fun station_never_contains_code() {
        val r = parse("【菜鸟驿站】取件码 6-3-2048，您的包裹已到恩施学院菜鸟驿站，请及时取件。")
        val station = r.station
        assertTrue("站点不该包含取件码：$station", !station.contains("2048"))
        assertTrue("站点不该以签名开头：$station", !station.contains("【"))
    }

    @Test
    fun shengtong_letter_code() {
        val r = parse("【顺丰速运】您的快件已到达恩施学院顺丰服务站，取件码：SF123456，请出示取件。")
        assertEquals("SF123456", r.code)
    }
}
