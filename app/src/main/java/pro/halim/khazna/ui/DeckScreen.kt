package pro.halim.khazna.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pro.halim.khazna.data.Card
import pro.halim.khazna.data.CardPack
import pro.halim.khazna.data.Entry
import pro.halim.khazna.data.Progress

val Corner = RoundedCornerShape(6.dp)

@Composable
fun DeckScreen(
    pack: CardPack,
    progress: Progress,
    onVisit: (Int) -> Unit,
    onSave: (Card) -> Unit,
    onPick: (Card, String) -> Unit,
    onGrade: (Card, Boolean) -> Unit,
    onOpen: (Card) -> Unit,
    onVault: () -> Unit,
) {
    val deck = progress.deck
    val pager = rememberPagerState(initialPage = progress.position) { deck.size + 1 }
    val scope = rememberCoroutineScope()
    val tilt = rememberTilt()
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect(onVisit)
    }
    val done = pager.currentPage >= deck.size
    Box(Modifier.fillMaxSize().background(if (done) Paper.ground else pack.byId.getValue(deck[pager.currentPage].id).kind.note.ground)) {
        VerticalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapPositionalThreshold = 0.15f),
        ) { page ->
            val entry = deck.getOrNull(page)
            if (entry == null) {
                ClosingPage(
                    saved = deck.count { it.id in progress.saved },
                    active = pager.settledPage == page,
                    tilt = tilt,
                    distance = { pager.distance(page) },
                    onAgain = { scope.launch { pager.animateScrollToPage(0) } },
                    onVault = onVault,
                )
            } else {
                CardPage(
                    entry = entry,
                    card = pack.byId.getValue(entry.id),
                    pick = progress.picks[entry.id],
                    saved = entry.id in progress.saved,
                    graded = entry.id in progress.graded,
                    active = pager.settledPage == page,
                    tilt = tilt,
                    distance = { pager.distance(page) },
                    onSave = onSave,
                    onPick = onPick,
                    onGrade = onGrade,
                    onOpen = onOpen,
                )
            }
        }
        Row(
            Modifier.statusBarsPadding().fillMaxWidth().padding(start = 24.dp, end = 14.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ink = if (done) Paper.ink else Ivory.text
            Text("Khazna", style = Type.brand, color = ink, modifier = Modifier.weight(1f).semantics { heading() })
            Text(
                if (done) "Done for today" else "${pager.currentPage + 1} of ${deck.size}",
                style = Type.small,
                color = ink,
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.clip(Corner).clickable(role = Role.Button, onClick = onVault).heightIn(min = 48.dp).padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Vault", style = Type.label, color = ink)
            }
        }
    }
}

fun figureText(figure: String) = buildAnnotatedString {
    figure.forEach {
        if (it == '×') withStyle(SpanStyle(fontFamily = Hanken, fontSize = 0.8.em)) { append(it) } else append(it)
    }
}

private fun PagerState.distance(page: Int) = currentPage - page + currentPageOffsetFraction

@Composable
private fun CardPage(
    entry: Entry,
    card: Card,
    pick: String?,
    saved: Boolean,
    graded: Boolean,
    active: Boolean,
    tilt: State<Offset>,
    distance: () -> Float,
    onSave: (Card) -> Unit,
    onPick: (Card, String) -> Unit,
    onGrade: (Card, Boolean) -> Unit,
    onOpen: (Card) -> Unit,
) {
    val note = card.kind.note
    val haptic = LocalHapticFeedback.current
    var shown by rememberSaveable(entry.id, entry.recall) { mutableStateOf(graded) }
    val choice = card.choice
    val asking = !entry.recall && choice != null && pick == null
    val hidden = asking || (entry.recall && !shown)
    val compact = LocalConfiguration.current.screenHeightDp < 700
    val title = when {
        entry.recall -> card.question
        choice != null && pick != null -> if (pick == "a") choice.verdictA else choice.verdictB
        else -> card.title
    }
    val body = when {
        entry.recall && shown -> card.move
        entry.recall -> "Answer in your head first, then check."
        choice != null && pick != null -> choice.answer
        else -> card.body
    }

    Column(Modifier.fillMaxSize().clipToBounds().background(note.ground)) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
            Engraving(card.id, card.keep, note.ink, note.second, active, tilt, distance)
            HeaderFade(note.ground)
            AnimatedContent(
                targetState = hidden,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith fadeOut() },
                label = "figure",
            ) { concealed ->
                Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val figure = if (concealed) "?" else card.figure
                    val size = when {
                        figure.length >= 7 -> 34.sp
                        figure.length >= 5 -> 40.sp
                        else -> 52.sp
                    }
                    Text(figureText(figure), style = Type.figure.copy(fontSize = size), color = Ivory.bright, maxLines = 1, softWrap = false)
                    if (!concealed) {
                        Text(
                            card.label,
                            style = Type.tiny,
                            color = note.ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(118.dp).offset(y = (-3).dp),
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(0f to note.ground.copy(alpha = 0f), 0.14f to note.ground.copy(alpha = 0.9f), 0.2f to note.ground))
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp),
        ) {
            Text(if (entry.recall) "You saved this one" else card.kind.label, style = Type.label, color = note.ink)
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                style = when {
                    entry.recall -> Type.title.copy(fontSize = 28.sp, lineHeight = 32.sp)
                    compact -> Type.title.copy(fontSize = 27.sp, lineHeight = 30.sp)
                    else -> Type.title
                },
                color = Ivory.text,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            Text(body, style = Type.body, color = Ivory.body)
            if (asking) {
                Spacer(Modifier.height(16.dp))
                listOf("a" to choice.a, "b" to choice.b).forEach { (key, text) ->
                    OutlineAction(text, note, Modifier.fillMaxWidth().padding(bottom = 10.dp), minHeight = 60, start = true) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPick(card, key)
                    }
                }
            }
            Spacer(Modifier.height(if (asking) 6.dp else 22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    entry.recall && !shown -> FillAction("Show the answer", note.ink, note.ground, Modifier.weight(1f)) { shown = true }
                    entry.recall && !graded -> {
                        OutlineAction("I forgot", note, Modifier.weight(1f)) { onGrade(card, false) }
                        FillAction("I knew it", note.ink, note.ground, Modifier.weight(1f)) { onGrade(card, true) }
                    }
                    asking -> Text(
                        "Choose first, then see the reasoning",
                        style = Type.small,
                        color = note.ink,
                        modifier = Modifier.weight(1f),
                    )
                    else -> FillAction(
                        if (entry.recall) "Read the full card" else "What to do about it",
                        note.ink,
                        note.ground,
                        Modifier.weight(1f),
                    ) { onOpen(card) }
                }
                if (!entry.recall) {
                    SaveButton(saved, note) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(card)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.HeaderFade(ground: Color) {
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .offset(y = (-32).dp)
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to ground, 0.62f to ground, 1f to ground.copy(alpha = 0f)))
            .statusBarsPadding()
            .height(96.dp),
    )
}

@Composable
private fun ClosingPage(
    saved: Int,
    active: Boolean,
    tilt: State<Offset>,
    distance: () -> Float,
    onAgain: () -> Unit,
    onVault: () -> Unit,
) {
    Column(Modifier.fillMaxSize().clipToBounds().background(Paper.ground)) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
            Engraving("closed", 1f, Paper.engraving, Paper.engraving, active, tilt, distance)
            HeaderFade(Paper.ground)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(0f to Paper.ground.copy(alpha = 0f), 0.16f to Paper.ground))
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp),
        ) {
            Text("The vault is closed until tomorrow", style = Type.closing, color = Paper.ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(14.dp))
            Text(
                when (saved) {
                    0 -> "There’s nothing left to scroll. Next time, save the cards you want to be tested on."
                    1 -> "There’s nothing left to scroll. The card you saved will come back as a question."
                    else -> "There’s nothing left to scroll. The $saved cards you saved will come back as questions."
                },
                style = Type.body,
                color = Paper.ink,
            )
            Spacer(Modifier.height(22.dp))
            FillAction("Read today’s cards again", Paper.ink, Ivory.bright, Modifier.fillMaxWidth(), onAgain)
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.fillMaxWidth().clip(Corner).clickable(role = Role.Button, onClick = onVault).heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Open the vault", style = Type.action, color = Paper.ink)
            }
        }
    }
}

@Composable
fun FillAction(text: String, fill: Color, ink: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(Corner).background(fill).clickable(role = Role.Button, onClick = onClick).heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.action, color = ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun OutlineAction(
    text: String,
    note: Note,
    modifier: Modifier = Modifier,
    minHeight: Int = 54,
    start: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier.clip(Corner).background(note.ground).border(1.dp, note.ink, Corner).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = minHeight.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = if (start) Alignment.CenterStart else Alignment.Center,
    ) {
        Text(text, style = if (start) Type.body else Type.action, color = Ivory.bright)
    }
}

@Composable
private fun SaveButton(saved: Boolean, note: Note, onClick: () -> Unit) {
    val path = remember { Path() }
    Box(
        Modifier.size(54.dp).clip(Corner).border(1.dp, note.ink, Corner).clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Save card"
                stateDescription = if (saved) "Saved" else "Not saved"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp, 23.dp)) {
            path.reset()
            path.moveTo(size.width * 0.08f, size.height * 0.05f)
            path.lineTo(size.width * 0.92f, size.height * 0.05f)
            path.lineTo(size.width * 0.92f, size.height * 0.95f)
            path.lineTo(size.width * 0.5f, size.height * 0.7f)
            path.lineTo(size.width * 0.08f, size.height * 0.95f)
            path.close()
            if (saved) drawPath(path, note.ink, style = Fill)
            drawPath(path, note.ink, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}
