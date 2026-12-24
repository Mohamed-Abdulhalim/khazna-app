package pro.halim.khazna.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import pro.halim.khazna.data.Card
import pro.halim.khazna.data.CardPack
import pro.halim.khazna.data.Kind
import pro.halim.khazna.data.Progress
import pro.halim.khazna.data.Scheduler

@Composable
fun VaultScreen(
    pack: CardPack,
    progress: Progress,
    updating: Boolean,
    updateNote: String?,
    onOpen: (Card) -> Unit,
    onResize: (Int) -> Unit,
    onUpdate: () -> Unit,
    onClose: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("all") }
    val kind = Kind.of(filter)
    val saved = pack.cards
        .filter { it.id in progress.saved && (kind == null || it.kind == kind) }
        .sortedBy { progress.saved.getValue(it.id).due }
    LazyColumn(Modifier.fillMaxSize().background(Paper.ground).statusBarsPadding().navigationBarsPadding()) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Vault", style = Type.closing, color = Paper.ink, modifier = Modifier.weight(1f).semantics { heading() })
                Box(
                    Modifier.clip(Corner).clickable(role = Role.Button, onClick = onClose).heightIn(min = 48.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Close", style = Type.label, color = Paper.ink)
                }
            }
            Text(
                "You’ve read ${pack.cards.count { it.id in progress.seen }} of ${pack.cards.size} cards.",
                style = Type.body,
                color = Paper.soft,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        item {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 18.dp)) {
                Text("Saved cards", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                Dropdown(
                    current = kind?.label ?: "Every kind",
                    options = listOf("all" to "Every kind") + Kind.entries.map { it.key to it.label },
                    onSelect = { filter = it },
                )
                Spacer(Modifier.height(6.dp))
                if (saved.isEmpty()) {
                    Text(
                        if (kind == null) "Nothing here yet. Tap the bookmark on a card and it comes back in three days as a question."
                        else "You haven’t saved any of this kind.",
                        style = Type.body,
                        color = Paper.soft,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                }
            }
        }
        items(saved, key = { it.id }) { card ->
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(card) }.padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(64.dp, 52.dp).clip(Corner).background(card.kind.note.ground).padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        figureText(card.figure),
                        style = Type.brand.copy(fontSize = if (card.figure.length > 5) Type.tiny.fontSize else Type.move.fontSize),
                        color = card.kind.note.ink,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.title, style = Type.label.copy(lineHeight = Type.small.lineHeight), color = Paper.ink)
                    Text(comesBack(progress.saved.getValue(card.id).due), style = Type.small, color = Paper.soft)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 34.dp, bottom = 32.dp)) {
                Text("Daily deck", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                Dropdown(
                    current = "${progress.size} cards a day",
                    options = Scheduler.sizes.map { it.toString() to "$it cards a day" },
                    onSelect = { onResize(it.toInt()) },
                )
                Text("A change starts with tomorrow’s deck.", style = Type.small, color = Paper.soft, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(34.dp))
                Text("New cards", style = Type.sheet, color = Paper.ink, modifier = Modifier.semantics { heading() })
                Text(
                    "Khazna works offline and never updates by itself. It only goes online when you tap this.",
                    style = Type.body,
                    color = Paper.soft,
                    modifier = Modifier.padding(top = 8.dp, bottom = 14.dp),
                )
                FillAction(if (updating) "Checking" else "Update cards", Paper.ink, Ivory.bright, Modifier.fillMaxWidth(), onUpdate)
                Text(
                    updateNote ?: "Card pack ${pack.version}, ${pack.cards.size} cards.",
                    style = Type.small,
                    color = Paper.ink,
                    modifier = Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

private fun comesBack(due: Long): String {
    val today = LocalDate.now().toEpochDay()
    return when {
        due <= today -> "Comes back in your next deck"
        due == today + 1 -> "Comes back tomorrow"
        else -> "Comes back on " + LocalDate.ofEpochDay(due).format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
    }
}

@Composable
private fun Dropdown(current: String, options: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(Corner).border(1.dp, Paper.soft, Corner).clickable(role = Role.DropdownList) { open = true }
                .heightIn(min = 52.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(current, style = Type.body, color = Paper.ink)
            Canvas(Modifier.size(12.dp, 7.dp)) {
                val tip = Offset(size.width / 2, size.height)
                drawLine(Paper.ink, Offset.Zero, tip, 1.8.dp.toPx(), StrokeCap.Round)
                drawLine(Paper.ink, Offset(size.width, 0f), tip, 1.8.dp.toPx(), StrokeCap.Round)
            }
        }
        DropdownMenu(open, { open = false }, containerColor = Ivory.text) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = Type.body, color = Paper.ink) },
                    onClick = {
                        open = false
                        onSelect(key)
                    },
                )
            }
        }
    }
}

@Composable
fun CardSheet(card: Card, full: Boolean, saved: Boolean, onRemove: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val ground = card.kind.note.ground
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(Paper.ground)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
    ) {
        if (full) {
            Text(card.kind.label, style = Type.label, color = Paper.soft)
            Text(card.title, style = Type.title, color = ground, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp).semantics { heading() })
            Text(card.body, style = Type.body, color = Paper.ink)
            card.choice?.let {
                Text("${it.a}, or ${it.b.replaceFirstChar(Char::lowercase)}?", style = Type.label, color = Paper.ink, modifier = Modifier.padding(top = 10.dp))
                Text(it.answer, style = Type.body, color = Paper.ink, modifier = Modifier.padding(top = 10.dp))
            }
            Rule()
        }
        Text("The move", style = Type.sheet, color = ground, modifier = Modifier.semantics { heading() })
        Text(card.move, style = Type.move, color = Paper.ink, modifier = Modifier.padding(top = 8.dp))
        Rule()
        Text("When this advice is wrong", style = Type.label, color = Paper.alarm, modifier = Modifier.semantics { heading() })
        Text(card.wrong, style = Type.body, color = Paper.ink, modifier = Modifier.padding(top = 6.dp))
        Rule()
        Text("How solid it is", style = Type.label, color = Paper.ink, modifier = Modifier.semantics { heading() })
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(card.solid.label) }
                append(" ")
                append(card.source)
            },
            style = Type.small,
            color = Paper.soft,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(24.dp))
        FillAction(if (full) "Back to the vault" else "Back to the deck", ground, Ivory.bright, Modifier.fillMaxWidth(), onClose)
        if (full && saved) {
            Box(
                Modifier.fillMaxWidth().padding(top = 4.dp).clip(Corner).clickable(role = Role.Button, onClick = onRemove).heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Remove from saved", style = Type.action, color = Paper.alarm)
            }
        }
    }
}

@Composable
private fun Rule() {
    Box(Modifier.fillMaxWidth().padding(vertical = 18.dp).height(1.dp).background(Paper.rule))
}
