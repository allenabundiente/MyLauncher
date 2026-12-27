package com.example.lynlauncher.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.plugin.BentoCardTypes
import java.util.Locale

/** Widget picker for LYN Home Card: choose one saved HOME card for the new widget. */
class LynCardWidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val manager = AppWidgetManager.getInstance(this)
        val info = runCatching { manager.getAppWidgetInfo(widgetId) }.getOrNull()
        val own = ComponentName(this, LynCardWidgetProvider::class.java)
        if (info != null && info.provider != own) {
            finish()
            return
        }
        val cards = runCatching { LynCardWidgets.allCards(this) }.getOrDefault(emptyList())
        val current = LynCardWidgets.storedKey(this, widgetId)
        setContent {
            ConfigScreen(cards = cards, current = current, onPick = ::pick, onCancel = { finish() })
        }
    }

    private fun pick(key: String) {
        val clean = LynCardWidgets.cleanKey(key) ?: return
        LynCardWidgets.storeKey(this, widgetId, clean)
        LynCardWidgetProvider.refreshWidget(this, widgetId)
        LynCardWidgetProvider.scheduleTick(this)
        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }
}

private val Bg = Color(0xFF13110F)
private val CardBg = Color(0xFF1B1917)
private val VisibleText = Color(0xFFF4EFE4)
private val MutedText = Color(0xFFACA69B)
private val Amber = Color(0xFFF5BE6B)
private val Coral = Color(0xFFE57E57)

@androidx.compose.runtime.Composable
private fun ConfigScreen(
    cards: List<LynCardWidgets.CardEntry>,
    current: String?,
    onPick: (String) -> Unit,
    onCancel: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "LYN HOME CARD",
                color = VisibleText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Text(
                text = "PICK A HOME CARD TO SHOW IN THIS WIDGET.",
                color = Amber,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            if (cards.isEmpty()) {
                Text(
                    text = "NO HOME CARDS YET. OPEN LYN, ADD A CARD ON HOME, THEN ADD THIS WIDGET AGAIN.",
                    color = MutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    var lastVariant = ""
                    cards.forEach { entry ->
                        if (entry.variant != lastVariant) {
                            lastVariant = entry.variant
                            Text(
                                text = entry.variant.uppercase(Locale.US).replace('_', ' '),
                                color = Amber,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (entry.key == current) Color(0xFF2E2A26) else CardBg)
                                .clickable { onPick(entry.key) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PAGE ${entry.pageIndex + 1} · ${BentoCardTypes.label(entry.card.type)}" +
                                        if (entry.key == current) " · CURRENT" else "",
                                    color = VisibleText,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = entry.preview,
                                    color = MutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    maxLines = 2,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = "CANCEL",
                    color = Bg,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Coral)
                        .clickable { onCancel() }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}
