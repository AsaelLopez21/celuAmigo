package com.example.celuamigo.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.celuamigo.R
import com.example.celuamigo.models.BubbleAction
import com.example.celuamigo.ui.theme.*

fun buildBubbleActions(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    surfaceVariant: Color,
    orderIds: List<String> = emptyList()
): List<BubbleAction> {
    val actions = listOf(
        BubbleAction(
            id    = "call",
            icon  = Icons.Default.Call,
            label = "Llamar",
            color = primary,
        ),
        BubbleAction(
            id    = "dial",
            icon  = Icons.Default.Dialpad,
            label = "Marcar número",
            color = primary,
        ),
        BubbleAction(
            id    = "messages",
            icon  = Icons.AutoMirrored.Filled.Message,
            label = "Mensajes",
            color = primary,
        ),
        BubbleAction(
            id    = "settings",
            icon  = Icons.Default.Settings,
            label = "Ajustes",
            color = secondary,
        ),
        BubbleAction(
            id    = "fix",
            icon  = Icons.Default.Build,
            label = "Resolver problema",
            color = tertiary,
        ),
        BubbleAction(
            id    = "close",
            icon  = Icons.Default.Close,
            label = "Cerrar",
            color = surfaceVariant,
        ),
    )

    if (orderIds.isEmpty()) return actions

    return actions.sortedBy { action ->
        val index = orderIds.indexOf(action.id)
        if (index != -1) index else Int.MAX_VALUE
    }
}

@Composable
fun FloatingBubble(
    onAction: (String) -> Unit,
    orderIds: List<String> = emptyList(),
) {
    val actions = buildBubbleActions(
        primary = MaterialTheme.colorScheme.primary,
        secondary = MaterialTheme.colorScheme.secondary,
        tertiary = MaterialTheme.colorScheme.tertiary,
        surfaceVariant = MaterialTheme.colorScheme.surfaceVariant,
        orderIds = orderIds
    )
    var isExpanded by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {

        AnimatedVisibility(
            visible = isExpanded,
            enter   = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit    = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                actions.forEach { action ->
                    BubbleActionButton(
                        action = action,
                        onClick = {
                            isExpanded = false
                            onAction(action.id)
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(64.dp)
                .clickable { isExpanded = !isExpanded }
                .shadow(10.dp, CircleShape) 
                .clip(CircleShape)          
        ) {
            if (isExpanded) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar menú",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }
            } else {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Celuamigo",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun BubbleActionButton(
    action: BubbleAction,
    onClick: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick          = onClick,
        containerColor   = action.color,
        contentColor     = if (action.id == "close") MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
        elevation        = FloatingActionButtonDefaults.elevation(4.dp),
        icon = {
            Icon(
                imageVector        = action.icon,
                contentDescription = action.label,
                modifier           = Modifier.size(20.dp),
            )
        },
        text = {
            Text(
                text       = action.label,
                fontSize   = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
    )
}
