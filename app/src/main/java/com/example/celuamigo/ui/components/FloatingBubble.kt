package com.example.celuamigo.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import com.example.celuamigo.helpers.BubbleDataHelper
import com.example.celuamigo.models.BubbleAction

/**
 * Componente de la burbuja flotante que despliega el menú de acciones.
 */
@Composable
fun FloatingBubble(
    onAction: (String) -> Unit,
    orderIds: List<String> = emptyList(),
) {
    val actions = BubbleDataHelper.buildBubbleActions(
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

        MainBubbleIcon(
            isExpanded = isExpanded,
            onClick = { isExpanded = !isExpanded }
        )
    }
}

@Composable
private fun MainBubbleIcon(
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(10.dp, CircleShape) 
            .clip(CircleShape)
            .clickable(onClick = onClick)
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
