package com.pranshulgg.clockmaster.expressive.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

@Composable
fun ClockDock(
    destinations: List<Tab>,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    showAdd: Boolean,
    addLabel: String,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    enableGlow: Boolean = false,
    pagePosition: (() -> Float)? = null,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val blue = MaterialTheme.colorScheme.primary
    val dockTint = if (dark) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = .92f) else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = .92f)

    BoxWithConstraints(
        modifier = modifier.widthIn(max = DOCK_STAGE_WIDTH + 16.dp).fillMaxWidth().padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val addSize = minOf(DOCK_HEIGHT, (maxWidth - 218.dp).coerceAtLeast(48.dp))
        val dockWidth = minOf(DOCK_WIDTH, (maxWidth - addSize - FAB_GAP).coerceAtLeast(0.dp))

        Row(
            modifier = Modifier.width(if (showAdd) dockWidth + FAB_GAP + addSize else dockWidth),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FAB_GAP),
        ) {
            Box(
                modifier = Modifier
                    .width(dockWidth)
                    .height(DOCK_HEIGHT)
                    .glass(
                        RoundedCornerShape(DOCK_HEIGHT / 2),
                        dockTint,
                        .88f,
                        shadowElevation = 0.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    val selectedIndex = destinations.indexOf(selected).coerceAtLeast(0)
                    val itemWidth = maxWidth / destinations.size
                    val indicatorSize = minOf(50.dp, ((dockWidth - 16.dp) / 4 - 4.dp).coerceAtLeast(28.dp))
                    Box(
                        modifier = Modifier
                            .offset {
                                val position = pagePosition?.invoke()?.coerceIn(0f, destinations.lastIndex.toFloat())
                                val x = if (position == null) {
                                    itemWidth * selectedIndex + (itemWidth - indicatorSize) / 2
                                } else {
                                    itemWidth * position + (itemWidth - indicatorSize) / 2
                                }
                                IntOffset(x.roundToPx(), ((DOCK_HEIGHT - indicatorSize) / 2).roundToPx())
                            }
                            .size(indicatorSize)
                            .clip(CircleShape)
                            .background(if (dark) Color(0xFF24303B) else Color.White.copy(alpha = .99f)),
                    )
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        destinations.forEach { d ->
                            DockItem(
                                tab = d,
                                selected = d == selected,
                                iconColor = if (dark) Color.White.copy(alpha = .94f) else blue,
                                onClick = { onSelect(d) },
                            )
                        }
                    }
                }
            }

            if (showAdd) {
                Box(
                    modifier = Modifier
                        .size(addSize)
                        .clip(CircleShape)
                        .glass(
                            CircleShape,
                            if (dark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .78f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = .68f),
                            .92f,
                            shadowElevation = 0.dp,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAdd,
                        )
                        .clearAndSetSemantics {
                            contentDescription = addLabel
                            role = Role.Button
                            onClick(label = addLabel) { onAdd(); true }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(31.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.DockItem(tab: Tab, selected: Boolean, iconColor: Color, onClick: () -> Unit) {
    val tint = if (selected) MaterialTheme.colorScheme.onSurface else iconColor
    Box(
        modifier = Modifier
            .weight(1f)
            .height(DOCK_HEIGHT)
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (tab) {
            Tab.WORLD -> RotatingGlobe(
                phase = { 0f },
                tint = tint,
                modifier = Modifier.size(27.dp).clearAndSetSemantics { contentDescription = tab.label },
            )
            Tab.STOPWATCH -> StopwatchDockIcon(
                phase = { 0f },
                tint = tint,
                modifier = Modifier.size(27.dp).clearAndSetSemantics { contentDescription = tab.label },
            )
            else -> Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier.size(27.dp),
            )
        }
    }
}

val DOCK_HEIGHT = 72.dp
private val DOCK_WIDTH = 252.dp
private val FAB_GAP = 10.dp
private val DOCK_STAGE_WIDTH = DOCK_WIDTH + FAB_GAP + DOCK_HEIGHT
