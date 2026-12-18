package com.doryemta.app.data

import android.content.Context
import org.json.JSONArray

/**
 * بيقرا أماكن الماكينات والفروع من assets/places.json.
 * البيانات دي أماكن حقيقية متجمعة من خرائط OpenStreetMap (رخصة ODbL)،
 * والإحداثيات تقريبية على مستوى الشارع.
 */
class PlaceRepository(private val context: Context) {

    fun loadPlaces(): List<Place> {
        val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        val array = JSONArray(text)
        val places = ArrayList<Place>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id")
            if (id.isBlank()) continue
            places += Place(
                id = id,
                kind = PlaceKind.fromKey(item.optString("kind")),
                name = item.optString("name"),
                bank = item.optString("bank"),
                area = item.optString("area"),
                areaId = item.optString("areaId"),
                latitude = item.optDouble("lat", 0.0),
                longitude = item.optDouble("lon", 0.0),
                address = item.optString("address"),
                nameEn = item.optString("nameEn")
            )
        }
        return places
    }

    private companion object {
        const val ASSET_NAME = "places.json"
    }
}
