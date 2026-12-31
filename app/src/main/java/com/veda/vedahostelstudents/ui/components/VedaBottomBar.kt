package com.veda.vedahostelstudents.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CorporateFare
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CorporateFare
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veda.vedahostelstudents.ui.theme.VedaAccentSoft
import com.veda.vedahostelstudents.ui.theme.VedaBorderSubtle
import com.veda.vedahostelstudents.ui.theme.VedaNavSelected
import com.veda.vedahostelstudents.ui.theme.VedaNavUnselected
import com.veda.vedahostelstudents.ui.theme.VedaSurface

enum class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", "Today", Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
    ACTIVITY("activity", "Activity", Icons.Filled.Timeline, Icons.Outlined.Timeline),
    HOSTEL("hostel", "Hostel", Icons.Filled.CorporateFare, Icons.Outlined.CorporateFare),
    ME("me", "Me", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun VedaBottomBar(
    currentTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    pagerPosition: (() -> Float)? = null
) {
    val fallback by animateFloatAsState(
        targetValue = currentTab.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = .9f, stiffness = 320f),
        label = "tabTrailPosition"
    )
    val trailColor = VedaAccentSoft
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(23.dp),
            color = VedaSurface,
            border = BorderStroke(1.dp, VedaBorderSubtle),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .padding(horizontal = 5.dp, vertical = 3.dp)
                    .fluidTabTrail(BottomTab.entries.size, { pagerPosition?.invoke() ?: fallback }, trailColor, 46),
                verticalAlignment = Alignment.Top
            ) {
                BottomTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val tint by animateColorAsState(
                        if (selected) VedaNavSelected else VedaNavUnselected,
                        animationSpec = tween(180),
                        label = "navigationTint"
                    )
                    val scale by animateFloatAsState(
                        if (selected) 1f else .88f,
                        spring(dampingRatio = 1f, stiffness = 450f),
                        label = "tabScale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 55.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .selectable(selected = selected, role = Role.Tab) { onTabSelected(tab) }
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 29.dp)
                                .graphicsLayer { scaleX = scale; scaleY = scale },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                modifier = Modifier.size(21.dp),
                                tint = tint
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
