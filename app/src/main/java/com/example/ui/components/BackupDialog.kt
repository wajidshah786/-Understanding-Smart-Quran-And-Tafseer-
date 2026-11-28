package com.example.ui.components

import com.example.ui.i18n.hasRtlScript
import com.example.ui.i18n.tr
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.BackupManager
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.util.SafeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Feature #29: save everything to one file the user picks (Downloads, Google Drive …) and
 * bring it back on this or another phone. Uses the system file picker, so no storage
 * permission is needed.
 */
@Composable
fun BackupDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val en = com.example.ui.i18n.isEnglishUi()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val json = BackupManager.export(context)
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) } != null
                } catch (e: Exception) {
                    SafeLog.ignored("BackupDialog.save", e); false
                }
            }
            busy = false
            isError = !ok
            message = if (ok && en) "✓ Backup saved. Use 'Restore' with this file on a new phone." else if (ok) "✓ بیک اپ محفوظ ہو گیا۔ یہ فائل نئے فون میں \"بحال کریں\" سے واپس لائی جا سکتی ہے۔"
            else if (en) "The backup could not be saved — please try again." else "بیک اپ محفوظ نہیں ہو سکا — دوبارہ کوشش کریں۔"
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: throw BackupManager.BadBackupException("empty")
                    Result.success(BackupManager.restore(context, text))
                } catch (e: Exception) {
                    SafeLog.ignored("BackupDialog.restore", e)
                    Result.failure(e)
                }
            }
            busy = false
            result.onSuccess { s ->
                isError = false
                message = if (en) {
                    "✓ Restored: ${s.bookmarksAdded} bookmarks, ${s.notesAdded} notes, ${s.quizAdded} quiz results" +
                        (if (s.progressRestored) ", reading position" else "") + ", ${s.settingFiles} settings groups."
                } else {
                    "✓ بحال ہو گیا: ${s.bookmarksAdded} بک مارک، ${s.notesAdded} نوٹس، ${s.quizAdded} کوئز نتائج" +
                        (if (s.progressRestored) "، پڑھنے کی جگہ" else "") + "، ${s.settingFiles} ترتیبات۔"
                }
            }.onFailure { e ->
                isError = true
                message = when {
                    e is BackupManager.BadBackupException && en -> "This is not a backup file of this app."
                    e is BackupManager.BadBackupException -> "یہ اس ایپ کی بیک اپ فائل نہیں ہے۔"
                    en -> "The file could not be read — please try again."
                    else -> "فائل نہیں پڑھی جا سکی — دوبارہ کوشش کریں۔"
                }
            }
        }
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(shape = RoundedCornerShape(20.dp), color = IbadatColors.Ivory, modifier = Modifier.testTag("backup_dialog")) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.End) {
                BLabel(tr("💾 بیک اپ اور بحالی", "💾 Backup & restore"), 18, IbadatColors.EmeraldDark, bold = true)
                BLabel(
                    if (en) "Bookmarks, notes, reading position, quiz, qaza prayers, Ramadan and tasbeeh records, hifz and all settings in one file. " +
                        "You save the file yourself (Downloads or Google Drive) — the app uploads nothing."
                    else "بک مارکس، نوٹس، پڑھنے کی جگہ، کوئز، قضا نمازیں، رمضان و تسبیح کا ریکارڈ، حفظ اور ساری ترتیبات ایک فائل میں۔ " +
                        "فائل آپ خود محفوظ کرتے ہیں (Downloads یا Google Drive) — ایپ کچھ اپ لوڈ نہیں کرتی۔",
                    12, IbadatColors.Muted
                )
                BigButton(tr("⬆ بیک اپ بنائیں", "⬆ Create backup"), "backup_save", enabled = !busy) {
                    message = null; saveLauncher.launch(BackupManager.suggestedFileName())
                }
                BigButton(tr("⬇ بیک اپ سے بحال کریں", "⬇ Restore from backup"), "backup_restore", enabled = !busy, outlined = true) {
                    message = null; openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }
                BLabel(tr("بحال کرنے سے موجودہ بک مارکس / نوٹس نہیں مٹتے — صرف نئے شامل ہوتے ہیں۔", "Restoring never deletes your current bookmarks / notes — only missing ones are added."), 11, IbadatColors.Muted)
                if (busy) CircularProgressIndicator(color = IbadatColors.EmeraldDark, modifier = Modifier.align(Alignment.CenterHorizontally))
                message?.let {
                    BLabel(it, 13, if (isError) Color(0xFFB91C1C) else IbadatColors.EmeraldLight, bold = true, modifier = Modifier.testTag("backup_message"))
                }
                TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(tr("بند کریں", "Close"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                }
            }
        }
    }
}

@Composable
private fun BigButton(text: String, tag: String, enabled: Boolean, outlined: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (outlined) Color.White else IbadatColors.EmeraldDark,
        border = BorderStroke(1.2.dp, IbadatColors.EmeraldDark),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        BLabel(
            text, 16, if (outlined) IbadatColors.EmeraldDark else IbadatColors.GoldBright, bold = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), center = true
        )
    }
}

@Composable
private fun BLabel(text: String, size: Int, color: Color, bold: Boolean = false, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = if (text.hasRtlScript()) JameelNooriNastaleeqFontFamily else null,
        fontSize = size.sp,
        lineHeight = (size * 1.55f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        textAlign = if (center) TextAlign.Center else if (text.hasRtlScript()) TextAlign.Right else TextAlign.Start,
        style = TextStyle(textDirection = if (text.hasRtlScript()) TextDirection.Rtl else TextDirection.Ltr)
    )
}
