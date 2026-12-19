package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraSkyBlue
import com.example.ui.theme.AuroraTealGlow
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassFillLight
import com.example.ui.theme.GlassFillMedium
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.GlassRimCyan
import com.example.ui.theme.GlassRimSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MedoAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = ObsidianVoid)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraTealGlow.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.20f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.78f, size.height * 0.20f),
                radius = size.maxDimension * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraIndigo.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.36f),
                    radius = size.maxDimension * 0.60f
                ),
                center = Offset(size.width * 0.22f, size.height * 0.36f),
                radius = size.maxDimension * 0.60f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraViolet.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.68f, size.height * 0.80f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.68f, size.height * 0.80f),
                radius = size.maxDimension * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraCyan.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.30f, size.height * 0.88f),
                    radius = size.maxDimension * 0.45f
                ),
                center = Offset(size.width * 0.30f, size.height * 0.88f),
                radius = size.maxDimension * 0.45f
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val fillBrush = remember(highlighted) {
        Brush.linearGradient(
            colors = if (highlighted) {
                listOf(
                    Color(0x28FFFFFF),
                    Color(0x164CC9FF),
                    Color(0x187B5CFF)
                )
            } else {
                listOf(
                    GlassFillLight,
                    GlassFillMedium,
                    GlassFillSubtle
                )
            }
        )
    }
    val borderBrush = remember(highlighted) {
        Brush.linearGradient(
            colors = if (highlighted) {
                listOf(
                    GlassRimBright,
                    GlassRimCyan,
                    AuroraViolet.copy(alpha = 0.45f)
                )
            } else {
                listOf(
                    Color(0x52FFFFFF),
                    GlassRimSubtle,
                    Color(0x385BB8FF)
                )
            }
        )
    }

    val baseModifier = modifier
        .shadow(
            elevation = if (highlighted) 20.dp else 10.dp,
            shape = shape,
            ambientColor = AuroraCyan.copy(alpha = 0.25f),
            spotColor = Color.Black.copy(alpha = 0.7f)
        )
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)

    val interactiveModifier = if (onClick != null) {
        baseModifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = AuroraCyan.copy(alpha = 0.35f)),
            onClick = onClick
        )
    } else {
        baseModifier
    }

    Box(modifier = interactiveModifier, content = content)
}

@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    badgeDot: Boolean = false,
    tint: Color = TextPrimary
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0x26FFFFFF), Color(0x10FFFFFF))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0x55FFFFFF), Color(0x1EFFFFFF))
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = AuroraCyan.copy(alpha = 0.4f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF5A5F))
            )
        }
    }
}

@Composable
fun MedoWordmark(
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 24f
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFamily
                )
            ) {
                append("MEDO ")
            }
            withStyle(
                SpanStyle(
                    brush = Brush.linearGradient(listOf(AuroraSkyBlue, AuroraCyan)),
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFamily
                )
            ) {
                append("AI")
            }
        },
        fontSize = fontSizeSp.sp,
        letterSpacing = 0.8.sp,
        modifier = modifier
    )
}

enum class BottomNavTab {
    HOME, PROJECTS, UPLOAD, PROFILE
}

@Composable
fun LiquidGlassFloatingDock(
    selectedTab: BottomNavTab,
    onSelectTab: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tabs = listOf(
        Triple(BottomNavTab.HOME, strings.navHome, Pair(Icons.Filled.Home, Icons.Outlined.Home)),
        Triple(BottomNavTab.PROJECTS, strings.navProjects, Pair(Icons.Filled.Folder, Icons.Outlined.Folder)),
        Triple(BottomNavTab.UPLOAD, strings.navUpload, Pair(Icons.Filled.Upload, Icons.Outlined.Upload)),
        Triple(BottomNavTab.PROFILE, strings.navProfile, Pair(Icons.Filled.Person, Icons.Outlined.Person))
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(30.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (tab, label, icons) ->
                    val isSelected = selectedTab == tab
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) TextPrimary else TextSecondary,
                        label = "tabTint"
                    )
                    val pillWidth by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 0.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "pillWidth"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = AuroraCyan.copy(alpha = 0.35f))
                            ) { onSelectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("bottom_nav_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .drawBehind {
                                    if (isSelected) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(AuroraCyan.copy(alpha = 0.45f), Color.Transparent)
                                            ),
                                            radius = size.maxDimension * 0.75f
                                        )
                                    }
                                }
                                .background(
                                    if (isSelected) {
                                        Brush.linearGradient(
                                            listOf(
                                                AuroraCyan.copy(alpha = 0.35f),
                                                AuroraViolet.copy(alpha = 0.25f)
                                            )
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            listOf(Color(0x18FFFFFF), Color(0x0BFFFFFF))
                                        )
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) GlassRimCyan else Color(0x28FFFFFF),
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) icons.first else icons.second,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) TextPrimary else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(AuroraCyan)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassNavRail(
    selectedTab: BottomNavTab,
    onSelectTab: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tabs = listOf(
        Triple(BottomNavTab.HOME, strings.navHome, Pair(Icons.Filled.Home, Icons.Outlined.Home)),
        Triple(BottomNavTab.PROJECTS, strings.navProjects, Pair(Icons.Filled.Folder, Icons.Outlined.Folder)),
        Triple(BottomNavTab.UPLOAD, strings.navUpload, Pair(Icons.Filled.Upload, Icons.Outlined.Upload)),
        Triple(BottomNavTab.PROFILE, strings.navProfile, Pair(Icons.Filled.Person, Icons.Outlined.Person))
    )

    LiquidGlassCard(
        modifier = modifier
            .fillMaxHeight()
            .padding(14.dp)
            .width(88.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            tabs.forEach { (tab, label, icons) ->
                val isSelected = selectedTab == tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("rail_nav_${tab.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) AuroraCyan.copy(alpha = 0.28f) else Color(0x14FFFFFF)
                            )
                            .border(
                                1.dp,
                                if (isSelected) GlassRimCyan else Color(0x28FFFFFF),
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) icons.first else icons.second,
                            contentDescription = label,
                            tint = if (isSelected) TextPrimary else TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) TextPrimary else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
