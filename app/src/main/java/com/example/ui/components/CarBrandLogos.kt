package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

data class CarBrandOption(
    val id: String,
    val name: String,
    val defaultSubtitle: String
)

object CarBrandCatalog {
    val brands: List<CarBrandOption> = listOf(
        CarBrandOption("akca", "AKCA CAR", "İyi yolculuklar, güvenli sürüşler."),
        CarBrandOption("togg", "Togg", "Akıllı yaşam alanı hazır."),
        CarBrandOption("mercedes", "Mercedes", "En iyisi ya da hiçbiri."),
        CarBrandOption("bmw", "BMW", "Sürüş keyfi başlıyor."),
        CarBrandOption("audi", "Audi", "Teknoloji ile bir adım önde."),
        CarBrandOption("vw", "Volkswagen", "Keyifli ve güvenli yolculuklar."),
        CarBrandOption("toyota", "Toyota", "Her yolda güvenle."),
        CarBrandOption("honda", "Honda", "Yolların enerjisi hazır."),
        CarBrandOption("ford", "Ford", "Yola çıkmaya hazır."),
        CarBrandOption("renault", "Renault", "Hayata tutkunla sür."),
        CarBrandOption("fiat", "Fiat", "Şehir ve yol seni bekliyor."),
        CarBrandOption("peugeot", "Peugeot", "Duyguların gücüyle."),
        CarBrandOption("hyundai", "Hyundai", "Yeni yolculuk başlıyor."),
        CarBrandOption("kia", "Kia", "İlham veren hareket."),
        CarBrandOption("opel", "Opel", "Alman mühendisliği hazır."),
        CarBrandOption("skoda", "Skoda", "Akıllı çözümlerle yolda."),
        CarBrandOption("seat", "SEAT", "Enerjini yola yansıt."),
        CarBrandOption("volvo", "Volvo", "Önce güvenlik, iyi sürüşler."),
        CarBrandOption("tesla", "Tesla", "Elektrikli sürüş aktif."),
        CarBrandOption("porsche", "Porsche", "Saf performans hazır."),
        CarBrandOption("dacia", "Dacia", "Her koşula hazır.")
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
    if (brandId == "akca") {
        Box(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
            Image(
                painter = painterResource(R.drawable.ic_akca_logo),
                contentDescription = "AKCA CAR",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val silverChrome = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFF1F5F9)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val crispFill = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), tint.copy(alpha = 0.96f)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val toggAccent = Brush.linearGradient(
            colors = listOf(accent, Color(0xFF00D2FF)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )

        when (brandId) {
            "renault" -> drawRenaultNouvelR(crispFill)
            "mercedes" -> drawSvgPath24(CarBrandSvgPaths.MERCEDES, silverChrome, paddingFraction = 0.05f, fillType = PathFillType.EvenOdd)
            "audi" -> drawSvgPath24(CarBrandSvgPaths.AUDI, silverChrome, paddingFraction = 0.02f, fillType = PathFillType.EvenOdd)
            "tesla" -> drawSvgPath24(CarBrandSvgPaths.TESLA, silverChrome, paddingFraction = 0.06f, fillType = PathFillType.NonZero)
            "hyundai" -> drawSvgPath24(CarBrandSvgPaths.HYUNDAI, silverChrome, paddingFraction = 0.03f, fillType = PathFillType.EvenOdd)
            "volvo" -> drawSvgPath24(CarBrandSvgPaths.VOLVO, silverChrome, paddingFraction = 0.04f, fillType = PathFillType.EvenOdd)
            "bmw" -> drawBmwRoundel(silverChrome)
            "vw" -> drawVolkswagenEmblem(silverChrome)
            "toyota" -> drawToyotaEmblem(silverChrome)
            "honda" -> drawHondaEmblem(silverChrome)
            "ford" -> drawFordEmblem(silverChrome)
            "fiat" -> drawFiatEmblem(silverChrome)
            "kia" -> drawKiaEmblem(crispFill)
            "opel" -> drawOpelBlitz(silverChrome)
            "dacia" -> drawDaciaLink(crispFill)
            "togg" -> drawToggEmblem(toggAccent, silverChrome)
            "seat" -> drawSeatEmblem(silverChrome)
            "skoda" -> drawSkodaEmblem(silverChrome)
            "peugeot" -> drawPeugeotCrest(silverChrome)
            "porsche" -> drawPorscheCrest(silverChrome)
            else -> drawRenaultNouvelR(crispFill)
        }
    }
}
