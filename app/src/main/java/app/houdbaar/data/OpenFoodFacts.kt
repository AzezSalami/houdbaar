package app.houdbaar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Looks up a barcode in Open Food Facts (https://openfoodfacts.org, Open Database License).
 * Only the barcode is sent; nothing else leaves the phone.
 */
object OpenFoodFacts {
    data class Product(
        val name: String,
        val content: String,
        val imageUrl: String?,
        val categories: List<String>,
    )

    suspend fun lookup(barcode: String): Product? = withContext(Dispatchers.IO) {
        if (!barcode.all { it.isDigit() }) return@withContext null
        val lang = Locale.getDefault().language
        val fields = "product_name,product_name_$lang,product_name_nl,product_name_en,brands,quantity,image_front_small_url,image_front_url,categories_tags"
        val url = URL("https://world.openfoodfacts.org/api/v2/product/$barcode.json?fields=$fields")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", "Houdbaar-Android/1.0 (personal pantry app)")
            if (conn.responseCode != 200) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            if (json.optInt("status") != 1) return@withContext null
            val p = json.optJSONObject("product") ?: return@withContext null
            val name = listOf("product_name_$lang", "product_name", "product_name_nl", "product_name_en")
                .map { p.optString(it).trim() }
                .firstOrNull { it.isNotEmpty() }
                ?: return@withContext null
            val tags = p.optJSONArray("categories_tags")
            val categories = (0 until (tags?.length() ?: 0)).map { tags!!.optString(it) }
            Product(
                name = name,
                content = p.optString("quantity").trim(),
                imageUrl = (p.optString("image_front_small_url").ifBlank { p.optString("image_front_url") }).ifBlank { null },
                categories = categories,
            )
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
