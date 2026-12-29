package com.keepsake.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.DockSurface
import com.keepsake.app.ui.theme.Radius
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

enum class KeepsakeTab(
    val label: String,
    val icon: ImageVector
) {
    Journal("Journal", Icons.Outlined.AutoStories),
    Notes("Notes", Icons.Outlined.EditNote),
    Focus("Focus", Icons.Outlined.Timer),
    Profile("Profile", Icons.Outlined.Tune)
}

/**
 * Slim floating shadcn-style bottom navigation dock:
 * - Solid #111110 at 96% alpha with crisp 1dp hairline border (#F4F3EE 10%).
 * - Muted icons with bone active state.
 * - Flat rounded #B34F2B center Search button (zero outer glow).
 */
@Composable
fun KeepsakeBottomBar(
    selectedTab: KeepsakeTab?,
    onTabSelected: (KeepsakeTab) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dockShape = RoundedCornerShape(Radius.full)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(dockShape)
                .background(DockSurface)
                .border(width = 1.dp, color = Bone.copy(alpha = 0.10f), shape = dockShape)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarTabItem(
                tab = KeepsakeTab.Journal,
                selected = selectedTab == KeepsakeTab.Journal,
                onClick = { onTabSelected(KeepsakeTab.Journal) },
                modifier = Modifier.weight(1f)
            )
            BottomBarTabItem(
                tab = KeepsakeTab.Notes,
                selected = selectedTab == KeepsakeTab.Notes,
                onClick = { onTabSelected(KeepsakeTab.Notes) },
                modifier = Modifier.weight(1f)
            )

            // Clean flat rounded terracotta Search button
            Box(
                modifier = Modifier.weight(0.9f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .pressScale(0.94f)
                        .size(42.dp)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(Terracotta)
                        .clickable(role = Role.Button, onClick = onSearchClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Bone,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            BottomBarTabItem(
                tab = KeepsakeTab.Focus,
                selected = selectedTab == KeepsakeTab.Focus,
                onClick = { onTabSelected(KeepsakeTab.Focus) },
                modifier = Modifier.weight(1f)
            )
            BottomBarTabItem(
                tab = KeepsakeTab.Profile,
                selected = selectedTab == KeepsakeTab.Profile,
                onClick = { onTabSelected(KeepsakeTab.Profile) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomBarTabItem(
    tab: KeepsakeTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) Bone.copy(alpha = 0.08f) else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "tab_pill_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Bone else WarmGray.copy(alpha = 0.72f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "tab_icon_tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) Bone else WarmGray.copy(alpha = 0.65f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "tab_label_tint"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .pressScale(0.95f)
            .padding(horizontal = 2.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(Radius.full))
            .background(pillBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = labelTint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
