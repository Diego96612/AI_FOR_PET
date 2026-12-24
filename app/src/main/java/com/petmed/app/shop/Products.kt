package com.petmed.app.shop

/**
 * 導購專區的飼料清單。只列法國皇家台灣官網查得到的一般零售乾糧（2026-12-24 查證），
 * 卡片只顯示官方商品名稱與官網寫的適用對象，不寫營養功能、不放處方食品。
 */
data class Food(
    val name: String,
    val audience: String,
    val url: String,
    val isCat: Boolean,
    /** 適用年齡（歲），含頭尾 */
    val minAge: Int = 0,
    val maxAge: Int = 99,
    /** 官網寫明給室內寵物 */
    val indoorOnly: Boolean = false,
    /** 適用成犬體重（公斤），只用在狗 */
    val minKg: Float = 0f,
    val maxKg: Float = 999f,
)

private const val CAT = "https://www.royalcanin.com/tw/cats/products/retail-products/"
private const val DOG = "https://www.royalcanin.com/tw/dogs/products/retail-products/"

val FOODS = listOf(
    Food("IN+7 室內熟齡貓專用乾糧", "7 歲以上室內熟齡貓", CAT + "indoor-7+-2548", true, minAge = 7, indoorOnly = true),
    Food("S36+7 絕育熟齡貓專用乾糧", "7 歲以上絕育後熟齡貓", CAT + "sterilised-7+-2560", true, minAge = 7),
    Food("IN27 室內成貓專用乾糧", "室內成貓", CAT + "indoor-27-2529", true, minAge = 1, maxAge = 6, indoorOnly = true),
    Food("F32 理想體態成貓專用乾糧", "1 歲以上成貓", CAT + "fit-32-2520", true, minAge = 1),
    Food("E33 挑嘴成貓濃郁香味乾糧", "1 歲以上挑嘴成貓", CAT + "aroma-exigent-2543", true, minAge = 1),
    Food("K36 幼貓專用乾糧", "4 至 12 個月幼貓", CAT + "kitten-2522", true, maxAge = 0),
    Food("MNINA+8 小型室內熟齡犬專用乾糧", "8 歲以上、10 公斤以下室內犬", DOG + "mini-indoor-senior--2435", false, minAge = 8, indoorOnly = true, maxKg = 10f),
    Food("MNA 小型成犬專用乾糧", "10 個月以上、10 公斤以下成犬", DOG + "mini-adult-3001", false, minAge = 1, maxKg = 10f),
    Food("MA 中型成犬專用乾糧", "1 歲以上、11 至 25 公斤成犬", DOG + "medium-adult-3004", false, minAge = 1, minKg = 10.01f, maxKg = 25f),
    Food("MNP 小型幼犬專用乾糧", "成犬體重 10 公斤以下的幼犬", DOG + "puppy---mini-3000", false, maxAge = 0, maxKg = 10f),
)

/** 依物種、年齡、是否住室內、體重篩選。年齡或體重不知道時，不用那一項篩。 */
fun foodsFor(isCat: Boolean, age: Int?, indoor: Boolean, weightKg: Float?): List<Food> = FOODS.filter { f ->
    f.isCat == isCat &&
        (age == null || age in f.minAge..f.maxAge) &&
        (!f.indoorOnly || indoor) &&
        (isCat || weightKg == null || weightKg in f.minKg..f.maxKg)
}
