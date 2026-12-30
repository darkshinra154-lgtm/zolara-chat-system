package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.theme.ZolaraPrimary
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.theme.ZolaraPrimaryDeep
import com.example.ui.theme.ZolaraPrimaryLight

private val StarterPromptsEn = listOf(
    "Write a warm birthday message for a close friend",
    "Suggest 5 fun weekend hangout ideas with a group",
    "Translate 'Looking forward to meeting you' into Arabic",
    "Summarize the best productivity habits for busy weeks"
)

private val StarterPromptsAr = listOf(
    "اكتب رسالة تهنئة جميلة لصديق مقرب بمناسبة عيد ميلاده",
    "اقترح 5 أفكار ممتعة لقضاء عطلة نهاية الأسبوع مع الأصدقاء",
    "ترجم عبارة 'سعدت بلقائك اليوم' إلى الإنجليزية بأسلوب لطيف",
    "لخص أفضل عادات الإنتاجية لأسابيع العمل المزدحمة"
)

@Composable
fun DiscoverTab(
    onOpenAiAssistant: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenNewsfeed: () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val starterPrompts = remember(isRtl) { if (isRtl) StarterPromptsAr else StarterPromptsEn }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.discover_title),
            actions = {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("discover_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = Color.White
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_ai_hero_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ZolaraPrimaryDeep, ZolaraPrimary, ZolaraPrimaryLight)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = R.drawable.img_zolara_icon,
                                    contentDescription = stringResource(R.string.ai_assistant_name),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.ai_assistant_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.discover_ai_subtitle),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.discover_ai_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { onOpenAiAssistant(null) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = ZolaraPrimaryDeep
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("discover_start_ai_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.discover_start_chat), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.discover_quick_actions),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.PersonSearch,
                            title = stringResource(R.string.quick_find_friends),
                            subtitle = stringResource(R.string.quick_find_friends_sub),
                            onClick = onOpenSearch,
                            testTag = "quick_action_find_friends",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.GroupAdd,
                            title = stringResource(R.string.quick_new_group),
                            subtitle = stringResource(R.string.quick_new_group_sub),
                            onClick = onOpenCreateGroup,
                            testTag = "quick_action_new_group",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.Call,
                            title = stringResource(R.string.quick_calls),
                            subtitle = stringResource(R.string.quick_calls_sub),
                            onClick = onOpenCalls,
                            testTag = "quick_action_calls",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.QrCodeScanner,
                            title = stringResource(R.string.qr_open_scanner),
                            subtitle = stringResource(R.string.quick_qr_sub),
                            onClick = onOpenQrScanner,
                            testTag = "quick_action_qr_scan",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.QrCode2,
                            title = stringResource(R.string.quick_qr),
                            subtitle = stringResource(R.string.qr_my_title),
                            onClick = onOpenQr,
                            testTag = "quick_action_qr",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.DynamicFeed,
                            title = stringResource(R.string.newsfeed_title),
                            subtitle = stringResource(R.string.tab_newsfeed),
                            onClick = onOpenNewsfeed,
                            testTag = "quick_action_newsfeed",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.discover_try_asking),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(starterPrompts.size) { index ->
                val prompt = starterPrompts[index]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAiAssistant(prompt) }
                        .testTag("starter_prompt_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ZolaraPrimary100),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ZolaraPrimaryDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Send prompt",
                            tint = ZolaraPrimaryDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZolaraPrimary100),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = ZolaraPrimaryDark
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
