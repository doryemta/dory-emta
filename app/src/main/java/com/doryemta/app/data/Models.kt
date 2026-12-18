package com.doryemta.app.data

/** نوع المكان: ماكينة صراف آلي أو فرع بنك. */
enum class PlaceKind(val key: String) {
    ATM("atm"),
    BANK("bank");

    companion object {
        fun fromKey(key: String): PlaceKind = if (key == "bank") BANK else ATM
    }
}

/** مكان واحد (ماكينة أو فرع) ببياناته الحقيقية من خرائط الشارع. */
data class Place(
    val id: String,
    val kind: PlaceKind,
    val name: String,
    val bank: String,
    val area: String,
    val areaId: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val nameEn: String
)

/** البلاغ اللي المستخدم بيبعته: ماكينة فيها فلوس ولا فاضية، أو فرع فاضي/متوسط/زحمة. */
enum class ReportValue(val key: String) {
    HAS_CASH("cash"),
    NO_CASH("empty"),
    QUIET("quiet"),
    MEDIUM("medium"),
    CROWDED("crowded");

    companion object {
        fun fromKey(key: String): ReportValue? = entries.firstOrNull { it.key == key }
    }
}

data class Report(
    val placeId: String,
    val value: ReportValue,
    val timestamp: Long
)

/** المكان مع حساباته: المسافة، آخر بلاغ، وهل هو في المفضلة. */
data class PlaceItem(
    val place: Place,
    val meters: Double?,
    val report: Report?,
    val favorite: Boolean,
    val reportIsStale: Boolean
)
