package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.tafsirdb.TafsirBookEntity
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.viewmodel.TafsirSource
import com.example.ui.viewmodel.TafsirUiState
import com.example.ui.viewmodel.TafsirViewModel

private val SelectedGreen = Color(0xFF115E3B)
private val SelectedGoldBorder = Color(0xFFD4AF37)
private val GoldBadge = Color(0xFFE5C158)
private val UnselectedCream = Color(0xFFF7F5F0)
private val UnselectedBorder = Color(0xFFE0DDD5)
private val Charcoal = Color(0xFF222222)

const val NO_TAFSIR_FOR_AYAH_NOTICE =
    "اس آیت کی الگ تفسیر اس کتاب میں درج نہیں ہے (ممکن ہے گزشتہ آیت کے ساتھ شامل ہو)۔"

/**
 * Offline 7-tafsir reader for one ayah. Put it inside a ModalBottomSheet or any screen:
 *
 *     ModalBottomSheet(onDismissRequest = { ... }) { TafsirSheetContent(surah = 2, ayah = 255) }
 */
@Composable
fun TafsirSheetContent(
    surah: Int,
    ayah: Int,
    modifier: Modifier = Modifier,
    viewModel: TafsirViewModel = viewModel()
) {
    LaunchedEffect(surah, ayah) { viewModel.setAyah(surah, ayah) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TafsirSheetContent(
        state = state,
        onSelectTafsir = viewModel::selectTafsir,
        onFontDecrease = viewModel::decreaseFont,
        onFontIncrease = viewModel::increaseFont,
        onRetry = viewModel::retry,
        modifier = modifier
    )
}

/** Stateless version (previews / tests). */
@Composable
fun TafsirSheetContent(
    state: TafsirUiState,
    onSelectTafsir: (String) -> Unit,
    onFontDecrease: () -> Unit,
    onFontIncrease: () -> Unit,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val text = state.tafsirText.orEmpty()
    val book = state.selectedBook

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            TafsirBookSelector(
                books = state.books,
                selectedId = state.selectedTafsirId,
                onSelect = onSelectTafsir
            )

            Spacer(Modifier.padding(top = 8.dp))
            TafsirToolbar(
                title = "${book?.nameUrdu.orEmpty()} • ${state.currentSurah}:${state.currentAyah}",
                canShare = text.isNotBlank(),
                fontSizeSp = state.fontSizeSp,
                onFontDecrease = onFontDecrease,
                onFontIncrease = onFontIncrease,
                onCopy = { copyToClipboard(context, shareText(state, text)) },
                onShare = { shareTafsir(context, shareText(state, text)) }
            )
            HorizontalDivider(color = UnselectedBorder)

            if (!state.isLoading && text.isNotBlank()) {
                SourceBadge(state.source)
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                    CircularProgressIndicator(color = SelectedGreen)
                }
                state.errorMessage != null -> Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NoticeText(state.errorMessage, state.fontSizeSp)
                    TextButton(onClick = onRetry) {
                        Text("دوبارہ کوشش کریں", fontFamily = JameelNooriNastaleeqFontFamily, color = SelectedGreen)
                    }
                }
                text.isBlank() -> NoticeText(NO_TAFSIR_FOR_AYAH_NOTICE, state.fontSizeSp)
                else -> TafsirBody(text, state.fontSizeSp, isEnglish = state.isEnglishText)
            }
        }
    }
}

@Composable
private fun TafsirBookSelector(books: List<TafsirBookEntity>, selectedId: String, onSelect: (String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(books, key = { it.tafsirId }) { book ->
            TafsirChip(book.nameUrdu, selected = book.tafsirId == selectedId, onClick = { onSelect(book.tafsirId) })
        }
    }
}

@Composable
private fun TafsirChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) SelectedGreen else UnselectedCream,
        border = if (selected) BorderStroke(1.5.dp, SelectedGoldBorder) else BorderStroke(1.dp, UnselectedBorder)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Box(
                    Modifier.size(18.dp).background(GoldBadge, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = SelectedGreen, modifier = Modifier.size(13.dp))
                }
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = if (selected) Color.White else Charcoal,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun TafsirToolbar(
    title: String,
    canShare: Boolean,
    fontSizeSp: Float,
    onFontDecrease: () -> Unit,
    onFontIncrease: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            modifier = Modifier.weight(1f),
            fontFamily = JameelNooriNastaleeqFontFamily,
            fontSize = 15.sp,
            color = SelectedGreen,
            maxLines = 1
        )
        TextButton(onClick = onFontDecrease, enabled = fontSizeSp > TafsirViewModel.FONT_RANGE.start) { Text("A-") }
        TextButton(onClick = onFontIncrease, enabled = fontSizeSp < TafsirViewModel.FONT_RANGE.endInclusive) { Text("A+") }
        IconButton(onClick = onCopy, enabled = canShare) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "کاپی کریں")
        }
        IconButton(onClick = onShare, enabled = canShare) {
            Icon(Icons.Filled.Share, contentDescription = "شیئر کریں")
        }
    }
}

@Composable
private fun TafsirBody(text: String, fontSizeSp: Float, isEnglish: Boolean) {
    // English books read left-to-right in a normal font; Urdu books right-to-left in Nastaliq.
    val style = remember(fontSizeSp, isEnglish) {
        TextStyle(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * if (isEnglish) 1.5f else 1.9f).sp,
            fontFamily = if (isEnglish) FontFamily.Default else JameelNooriNastaleeqFontFamily,
            textAlign = if (isEnglish) TextAlign.Left else TextAlign.Right,
            textDirection = if (isEnglish) TextDirection.Ltr else TextDirection.Rtl,
            color = Charcoal
        )
    }
    Box(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 10.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl) {
            Text(text, style = style, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SourceBadge(source: TafsirSource) {
    val label = when (source) {
        TafsirSource.ONLINE -> "آن لائن ماخذ"
        TafsirSource.BUNDLED -> "آف لائن (ایپ میں محفوظ)"
        TafsirSource.NONE -> return
    }
    Text(
        label,
        modifier = Modifier.padding(top = 6.dp),
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontSize = 12.sp,
        color = Color(0xFF8A7A3D)
    )
}

@Composable
private fun NoticeText(message: String, fontSizeSp: Float) {
    Text(
        message,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontSize = (fontSizeSp - 2f).sp,
        lineHeight = (fontSizeSp * 1.9f).sp,
        textAlign = TextAlign.Center,
        color = Color(0xFF6B6B6B)
    )
}

private fun shareText(state: TafsirUiState, text: String): String =
    "${state.selectedBook?.nameUrdu.orEmpty()} — ${state.currentSurah}:${state.currentAyah}\n\n$text"

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("tafsir", text))
    Toast.makeText(context, "کاپی ہو گیا", Toast.LENGTH_SHORT).show()
}

private fun shareTafsir(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "تفسیر شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
