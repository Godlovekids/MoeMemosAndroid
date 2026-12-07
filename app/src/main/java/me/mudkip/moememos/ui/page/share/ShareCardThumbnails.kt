package me.mudkip.moememos.ui.page.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.ShareCardConfig
import me.mudkip.moememos.data.model.ShareCardTemplate

fun ShareCardTemplate.titleRes(): Int = when (this) {
    ShareCardTemplate.PEACH -> R.string.share_tpl_peach
    ShareCardTemplate.EMERALD -> R.string.share_tpl_emerald
    ShareCardTemplate.RECEIPT -> R.string.share_tpl_receipt
    ShareCardTemplate.CALENDAR -> R.string.share_tpl_calendar
    ShareCardTemplate.FRAME -> R.string.share_tpl_frame
    ShareCardTemplate.DARK -> R.string.share_tpl_dark
    ShareCardTemplate.GRID -> R.string.share_tpl_grid
    ShareCardTemplate.GLASS -> R.string.share_tpl_glass
}

@Composable
fun ShareTemplateThumbnailItem(
    template: ShareCardTemplate,
    config: ShareCardConfig,
    selected: Boolean,
    dayText: String,
    monthDayText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbShape = RoundedCornerShape(12.dp)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (selected) 2.2.dp else 0.9.dp
    val labelColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .width(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(68.dp)
                .clip(thumbShape)
                .border(borderWidth, borderColor, thumbShape),
        ) {
            when (template) {
                ShareCardTemplate.PEACH -> {
                    val p = config.peachVariant.palette()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom)))
                            .padding(7.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            Modifier
                                .width(20.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(p.sub.copy(alpha = 0.55f))
                                .align(Alignment.CenterHorizontally)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                            ThumbBar(1f, p.ink.copy(alpha = 0.45f))
                            ThumbBar(0.82f, p.ink.copy(alpha = 0.35f))
                            ThumbBar(0.62f, p.ink.copy(alpha = 0.35f))
                        }
                        Box(
                            Modifier
                                .width(16.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(p.sub.copy(alpha = 0.65f))
                                .align(Alignment.CenterHorizontally)
                        )
                    }
                }

                ShareCardTemplate.EMERALD -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE8F3ED))
                            .padding(5.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .padding(5.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                Modifier
                                    .width(20.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF18B86A).copy(alpha = 0.35f))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                ThumbBar(1f, Color(0xFF94A3B8).copy(alpha = 0.55f))
                                ThumbBar(0.78f, Color(0xFF94A3B8).copy(alpha = 0.38f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(14.dp).height(2.5.dp).background(Color(0xFFCBD5E1)))
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFF18B86A))
                                )
                            }
                        }
                    }
                }

                ShareCardTemplate.RECEIPT -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE5E8EC))
                            .padding(5.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFCFCFA))
                                .padding(5.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.width(24.dp).height(3.dp).background(Color(0xFF64748B).copy(alpha = 0.6f)))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                ThumbBar(1f, Color(0xFF94A3B8).copy(alpha = 0.5f))
                                ThumbBar(0.75f, Color(0xFF94A3B8).copy(alpha = 0.4f))
                            }
                            Canvas(modifier = Modifier.width(30.dp).height(8.dp)) {
                                var x = 0f
                                var draw = true
                                while (x < size.width) {
                                    val w = 1.8.dp.toPx()
                                    if (draw) {
                                        drawRect(Color(0xFF23272D), Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                                    }
                                    x += w
                                    draw = !draw
                                }
                            }
                        }
                    }
                }

                ShareCardTemplate.CALENDAR -> {
                    val c = config.calendarVariant.palette()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.bg)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = dayText,
                            style = TextStyle(
                                color = c.ink,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 16.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().height(0.8.dp).background(c.line))
                            ThumbBar(1f, c.ink.copy(alpha = 0.35f))
                            ThumbBar(0.75f, c.ink.copy(alpha = 0.25f))
                        }
                        Box(
                            Modifier
                                .width(20.dp)
                                .height(2.5.dp)
                                .background(c.sub.copy(alpha = 0.45f))
                                .align(Alignment.Start)
                        )
                    }
                }

                ShareCardTemplate.FRAME -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF5F1E8))
                            .padding(5.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.4.dp, Color(0xFF2E4738))
                                .padding(4.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = monthDayText,
                                style = TextStyle(
                                    color = Color(0xFF2E4738),
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                ThumbBar(1f, Color(0xFF2E4738).copy(alpha = 0.35f))
                                ThumbBar(0.72f, Color(0xFF2E4738).copy(alpha = 0.25f))
                            }
                            Box(Modifier.width(18.dp).height(2.5.dp).background(Color(0xFF2E4738).copy(alpha = 0.5f)))
                        }
                    }
                }

                ShareCardTemplate.DARK -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF111317))
                            .padding(7.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "“",
                            style = TextStyle(
                                color = Color(0xFF32D583),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                lineHeight = 14.sp,
                            ),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ThumbBar(1f, Color.White.copy(alpha = 0.42f))
                            ThumbBar(0.78f, Color.White.copy(alpha = 0.26f))
                        }
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF32D583))
                                .align(Alignment.End)
                        )
                    }
                }

                ShareCardTemplate.GRID -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFFAF8F3))
                            .drawBehind {
                                val step = 7.dp.toPx()
                                val color = Color(0x33A89F8F)
                                var x = step
                                while (x < size.width) {
                                    drawLine(color, Offset(x, 0f), Offset(x, size.height), 0.6.dp.toPx())
                                    x += step
                                }
                                var y = step
                                while (y < size.height) {
                                    drawLine(color, Offset(0f, y), Offset(size.width, y), 0.6.dp.toPx())
                                    y += step
                                }
                            }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            Modifier
                                .width(22.dp)
                                .height(5.dp)
                                .background(Color(0x4D18B86A))
                                .align(Alignment.CenterHorizontally)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ThumbBar(1f, Color(0xFF2D2926).copy(alpha = 0.36f))
                            ThumbBar(0.74f, Color(0xFF2D2926).copy(alpha = 0.25f))
                        }
                        Box(
                            Modifier
                                .width(18.dp)
                                .height(2.5.dp)
                                .background(Color(0xFF8C8378).copy(alpha = 0.5f))
                                .align(Alignment.End)
                        )
                    }
                }

                ShareCardTemplate.GLASS -> {
                    val g = config.glassVariant.palette()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(g.start, g.end)))
                            .padding(5.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.84f))
                                .padding(5.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFFFF6B6B)))
                                Box(Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFFFFD166)))
                                Box(Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFF18B86A)))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                ThumbBar(1f, Color(0xFF64748B).copy(alpha = 0.42f))
                                ThumbBar(0.78f, Color(0xFF64748B).copy(alpha = 0.26f))
                            }
                            Box(Modifier.width(16.dp).height(2.5.dp).background(Color(0xFF94A3B8).copy(alpha = 0.55f)))
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(template.titleRes()),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ThumbBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(3.dp)
            .clip(CircleShape)
            .background(color),
    )
}
