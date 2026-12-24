package com.petmed.app

import com.petmed.app.interview.OrderProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrderProtocolTest {

    @Test
    fun 解析正常輸出() {
        val raw = """好的 {"items":[{"what":"眼藥水","times":["8:00","20:00"],"days":7,"who":"","note":""}],"unclear":["OS"]}"""
        val d = OrderProtocol.parse(raw)!!
        assertEquals("眼藥水", d.items[0].what)
        assertEquals(listOf("08:00", "20:00"), d.items[0].times)
        assertEquals("7", d.items[0].days)
        assertEquals(listOf("OS"), d.unclear)
    }

    @Test
    fun 壞掉的輸出回傳null() {
        assertNull(OrderProtocol.parse("看不清楚"))
        assertNull(OrderProtocol.parse("{\"items\":"))
        assertNull(OrderProtocol.parse("{\"foo\":1}"))
        assertNull(OrderProtocol.parse("{\"items\":[],\"unclear\":[]}"))
    }

    @Test
    fun 沒寫時間時依頻率建議() {
        val d = OrderProtocol.parse("""{"items":[{"what":"藥水","times":[],"note":"BID"}]}""")!!
        assertEquals(listOf("08:00", "20:00"), d.items[0].times)
    }

    @Test
    fun 頻率縮寫對照() {
        assertEquals("一天一次", OrderProtocol.frequencyOf("SID")?.label)
        assertEquals("一天三次", OrderProtocol.frequencyOf("口服 tid")?.label)
        assertEquals("一天四次", OrderProtocol.frequencyOf("QID")?.label)
        assertEquals("每 12 小時", OrderProtocol.frequencyOf("q12h")?.label)
        assertEquals("需要時", OrderProtocol.frequencyOf("BID PRN")?.label)
        assertNull(OrderProtocol.frequencyOf("ABIDE"))
    }

    @Test
    fun 時間格式檢查() {
        assertEquals("09:05", OrderProtocol.normalizeTime("9：05"))
        assertNull(OrderProtocol.normalizeTime("25:00"))
        assertNull(OrderProtocol.normalizeTime("早上"))
    }

    @Test
    fun 存檔後可以讀回() {
        val items = OrderProtocol.DEMO.items
        assertEquals(items, OrderProtocol.parseStored(OrderProtocol.toJson(items)))
    }
}
