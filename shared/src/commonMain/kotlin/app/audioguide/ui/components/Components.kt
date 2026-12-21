package app.audioguide.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxHeight
import app.audioguide.ui.theme.InventoryStyle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.audioguide.resources.Res
import app.audioguide.resources.listen
import app.audioguide.resources.stop
import app.audioguide.ui.AppIcons
import org.jetbrains.compose.resources.stringResource

/** Bouton écouter / stop. Le libellé de lecture peut être précisé (« Écouter la fiche »). */
@Composable
fun ListenButton(
    isSpeaking: Boolean,
    enabled: Boolean,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    playLabel: String = stringResource(Res.string.listen),
) {
    if (isSpeaking) {
        OutlinedButton(onClick = onStop, shape = RectangleShape, modifier = modifier) {
            Icon(AppIcons.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.stop))
        }
    } else {
        Button(onClick = onPlay, enabled = enabled, shape = RectangleShape, modifier = modifier) {
            Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(playLabel)
        }
    }
}

/** Page vide : un mot de salle en serif, une ligne en chasse fixe et, si utile, une action. Pas d'icône décorative. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(28.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic))
        if (body.isNotEmpty()) {
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(6.dp))
            Button(onClick = onAction, shape = RectangleShape) { Text(actionLabel) }
        }
    }
}

/** Intitulé de section : petites capitales espacées en chasse fixe, comme une rubrique de cartel. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = InventoryStyle.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Une ligne de la notice : libellé en chasse fixe, valeur, filet dessous. */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                label.uppercase(),
                style = InventoryStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(92.dp).padding(top = 2.dp),
            )
            Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Étiquette plate à filet, non interactive. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RectangleShape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
    }
}

/** En-tête de page : titre en serif et une ligne d'inventaire en chasse fixe. */
@Composable
fun ScreenHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        if (subtitle != null) {
            Text(subtitle, style = InventoryStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Passe-partout : l'image reste entière (jamais rognée) sur un carton clair avec une ombre portée légère.
 * [matting] est la largeur du bord de carton.
 */
@Composable
fun Mat(modifier: Modifier = Modifier, matting: Dp = 6.dp, content: @Composable () -> Unit) {
    Box(
        modifier = modifier.shadow(3.dp, RectangleShape).background(MatColor).padding(matting),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private val MatColor = Color(0xFFF4EFE3)

/** Accent d'une œuvre : une teinte de terre stable tirée de sa référence (pas de lecture des pixels de l'image). */
fun accentFor(reference: String): Color = AccentPalette[(reference.hashCode().toLong() and 0x7fffffff).toInt() % AccentPalette.size]

private val AccentPalette = listOf(
    Color(0xFF9C7A52), Color(0xFF5D86A8), Color(0xFF7E9A6E), Color(0xFFA85D4E), Color(0xFF8A7BA8), Color(0xFFB3924A),
)

/** Teinte du mur derrière une œuvre : l'accent dilué dans le fond. */
@Composable
fun wallTint(accent: Color, amount: Float = 0.22f): Color = lerp(MaterialTheme.colorScheme.background, accent, amount)

/** Numéro d'ordre façon registre (« 01 », « 02 »). */
fun registerNumber(index: Int): String = (index + 1).toString().padStart(2, '0')

/** Ligne de registre : numéro, vignette en passe-partout, titre, artiste et inventaire. */
@Composable
fun RegisterRow(
    number: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    caption: String? = null,
    note: String? = null,
    onClick: (() -> Unit)? = null,
    thumbnail: @Composable (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(number, style = InventoryStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(22.dp))
            if (thumbnail != null) thumbnail()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                caption?.let {
                    Text(it.uppercase(), style = InventoryStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                note?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MaterialTheme.typography.titleMedium.fontFamily, fontStyle = FontStyle.Italic), maxLines = 1)
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
