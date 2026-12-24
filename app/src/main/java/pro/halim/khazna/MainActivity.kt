package pro.halim.khazna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import pro.halim.khazna.ui.CardSheet
import pro.halim.khazna.ui.DeckScreen
import pro.halim.khazna.ui.LocalMotion
import pro.halim.khazna.ui.VaultScreen
import pro.halim.khazna.ui.motionAllowed

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val motion = motionAllowed(this)
        setContent {
            CompositionLocalProvider(LocalMotion provides motion) {
                KhaznaApp(viewModel())
            }
        }
    }
}

@Composable
fun KhaznaApp(model: KhaznaViewModel) {
    var vault by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var last by remember { mutableStateOf(open) }
    if (open != null) last = open
    val progress = model.progress
    val finished = progress.position >= progress.deck.size

    LifecycleResumeEffect(Unit) {
        model.refreshDay()
        onPauseOrDispose { }
    }
    StatusBarIcons(dark = (vault || finished) && open == null)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.hideBehind(vault || open != null)) {
            key(progress.day) {
                DeckScreen(
                    pack = model.pack,
                    progress = progress,
                    onVisit = model::visit,
                    onSave = model::toggleSaved,
                    onPick = model::pick,
                    onGrade = model::grade,
                    onOpen = { open = it.id },
                    onVault = { vault = true },
                )
            }
        }
        AnimatedVisibility(vault, enter = slideInVertically { it / 3 } + fadeIn(), exit = slideOutVertically { it / 3 } + fadeOut()) {
            BackHandler { vault = false }
            Box(Modifier.hideBehind(open != null)) {
                VaultScreen(
                    pack = model.pack,
                    progress = progress,
                    updating = model.updating,
                    updateNote = model.updateNote,
                    onOpen = { open = it.id },
                    onResize = model::resize,
                    onUpdate = model::update,
                    onClose = { vault = false },
                )
            }
        }
        AnimatedVisibility(open != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close") { open = null },
            )
        }
        AnimatedVisibility(
            open != null,
            modifier = Modifier.align(Alignment.BottomCenter).statusBarsPadding().padding(top = 32.dp),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            BackHandler { open = null }
            model.pack.byId[last]?.let { card ->
                CardSheet(
                    card = card,
                    full = vault,
                    saved = card.id in progress.saved,
                    onRemove = {
                        model.toggleSaved(card)
                        open = null
                    },
                    onClose = { open = null },
                )
            }
        }
    }
}

private fun Modifier.hideBehind(covered: Boolean) =
    if (covered) this.clearAndSetSemantics { } else this

@Composable
private fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    val activity = view.context as? ComponentActivity ?: return
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).run {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
