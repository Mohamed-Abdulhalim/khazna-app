package pro.halim.khazna.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pro.halim.khazna.R
import pro.halim.khazna.data.Kind

data class Note(val ground: Color, val ink: Color, val second: Color)

val Kind.note: Note
    get() = when (this) {
        Kind.Story -> Note(Color(0xFF2B0E14), Color(0xFFF0A58F), Color(0xFFB4525A))
        Kind.Principle -> Note(Color(0xFF06262B), Color(0xFF9ED9CF), Color(0xFF3E8E8C))
        Kind.Call -> Note(Color(0xFF26220A), Color(0xFFE3D27A), Color(0xFF93832F))
        Kind.Disagree -> Note(Color(0xFF191D3D), Color(0xFFBAC5F7), Color(0xFFE58FA8))
        Kind.Trap -> Note(Color(0xFF1F2020), Color(0xFFE4E2D8), Color(0xFFD9694F))
    }

object Paper {
    val ground = Color(0xFFE9ECE4)
    val ink = Color(0xFF1B1D1A)
    val soft = Color(0xFF43483F)
    val rule = Color(0xFFB4BAAC)
    val alarm = Color(0xFF9A2F2C)
    val engraving = Color(0xFFA8433F)
}

object Ivory {
    val bright = Color(0xFFFFFFFF)
    val text = Color(0xFFF4F1EA)
    val body = Color(0xFFE6E2DA)
}

val Bodoni = FontFamily(
    Font(R.font.bodoni_400, FontWeight.Normal),
    Font(R.font.bodoni_500, FontWeight.Medium),
)

val Hanken = FontFamily(
    Font(R.font.hanken_400, FontWeight.Normal),
    Font(R.font.hanken_500, FontWeight.Medium),
    Font(R.font.hanken_600, FontWeight.SemiBold),
)

object Type {
    val figure = TextStyle(fontFamily = Bodoni, fontWeight = FontWeight.Medium, fontSize = 52.sp, lineHeight = 54.sp, letterSpacing = (-0.02).em)
    val title = TextStyle(fontFamily = Bodoni, fontSize = 33.sp, lineHeight = 36.sp, letterSpacing = (-0.015).em, lineBreak = LineBreak.Heading)
    val closing = title.copy(fontSize = 42.sp, lineHeight = 44.sp)
    val sheet = TextStyle(fontFamily = Bodoni, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 32.sp)
    val brand = TextStyle(fontFamily = Bodoni, fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 26.sp)
    val body = TextStyle(fontFamily = Hanken, fontSize = 17.sp, lineHeight = 25.sp, lineBreak = LineBreak.Paragraph)
    val move = TextStyle(fontFamily = Hanken, fontSize = 18.sp, lineHeight = 26.sp)
    val action = TextStyle(fontFamily = Hanken, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp)
    val label = TextStyle(fontFamily = Hanken, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
    val small = TextStyle(fontFamily = Hanken, fontSize = 15.sp, lineHeight = 22.sp)
    val tiny = TextStyle(fontFamily = Hanken, fontSize = 13.sp, lineHeight = 16.sp, lineBreak = LineBreak.Heading)
}
