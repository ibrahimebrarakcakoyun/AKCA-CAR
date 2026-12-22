package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

data class CarBrandOption(
    val id: String,
    val name: String,
    val defaultSubtitle: String,
    @DrawableRes val logoRes: Int,
    val isMonochrome: Boolean = false
)

object CarBrandCatalog {
    /** Alphabetically sorted car brands (AKCA CAR naturally comes first before Audi). */
    val brands: List<CarBrandOption> = listOf(
        CarBrandOption("akca", "AKCA CAR", "İyi yolculuklar, güvenli sürüşler.", R.drawable.ic_akca_logo),
        CarBrandOption("audi", "Audi", "Teknoloji ile bir adım önde.", R.drawable.brand_audi, isMonochrome = true),
        CarBrandOption("bmw", "BMW", "Sürüş keyfi başlıyor.", R.drawable.brand_bmw),
        CarBrandOption("dacia", "Dacia", "Her koşula hazır.", R.drawable.brand_dacia, isMonochrome = true),
        CarBrandOption("fiat", "Fiat", "Şehir ve yol seni bekliyor.", R.drawable.brand_fiat, isMonochrome = true),
        CarBrandOption("ford", "Ford", "Yola çıkmaya hazır.", R.drawable.brand_ford),
        CarBrandOption("honda", "Honda", "Yolların enerjisi hazır.", R.drawable.brand_honda, isMonochrome = true),
        CarBrandOption("hyundai", "Hyundai", "Yeni yolculuk başlıyor.", R.drawable.brand_hyundai, isMonochrome = true),
        CarBrandOption("kia", "Kia", "İlham veren hareket.", R.drawable.brand_kia, isMonochrome = true),
        CarBrandOption("mercedes", "Mercedes", "En iyisi ya da hiçbiri.", R.drawable.brand_mercedes),
        CarBrandOption("opel", "Opel", "Alman mühendisliği hazır.", R.drawable.brand_opel, isMonochrome = true),
        CarBrandOption("peugeot", "Peugeot", "Duyguların gücüyle.", R.drawable.brand_peugeot),
        CarBrandOption("porsche", "Porsche", "Saf performans hazır.", R.drawable.brand_porsche),
        CarBrandOption("renault", "Renault", "Hayata tutkunla sür.", R.drawable.brand_renault, isMonochrome = true),
        CarBrandOption("seat", "SEAT", "Enerjini yola yansıt.", R.drawable.brand_seat, isMonochrome = true),
        CarBrandOption("skoda", "Skoda", "Akıllı çözümlerle yolda.", R.drawable.brand_skoda),
        CarBrandOption("tesla", "Tesla", "Elektrikli sürüş aktif.", R.drawable.brand_tesla),
        CarBrandOption("togg", "Togg", "Akıllı yaşam alanı hazır.", R.drawable.brand_togg),
        CarBrandOption("toyota", "Toyota", "Her yolda güvenle.", R.drawable.brand_toyota),
        CarBrandOption("vw", "Volkswagen", "Keyifli ve güvenli yolculuklar.", R.drawable.brand_vw, isMonochrome = true),
        CarBrandOption("volvo", "Volvo", "Önce güvenlik, iyi sürüşler.", R.drawable.brand_volvo, isMonochrome = true)
    )

    fun byId(id: String): CarBrandOption = brands.firstOrNull { it.id == id } ?: brands.first()
}

@Composable
fun CarBrandLogoGraphic(
    brandId: String,
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp
) {
    val brand = CarBrandCatalog.byId(brandId)
    if (brand.id == "akca") {
        Box(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
            Image(
                painter = painterResource(brand.logoRes),
                contentDescription = brand.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    // Apply dark tint on light backgrounds so white monochrome logos stay crisp and readable.
    val colorFilter = if (brand.isMonochrome && tint.luminance() < 0.35f) {
        ColorFilter.tint(Color(0xFF0F172A))
    } else {
        null
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(brand.logoRes),
            contentDescription = brand.name,
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize()
        )
    }
}
