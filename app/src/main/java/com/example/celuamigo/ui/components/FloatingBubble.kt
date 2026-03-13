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


fun buildBubbleActions(): List<BubbleAction> = listOf(
    BubbleAction(
        id    = "call",
        icon  = Icons.Default.Call,
        label = "Llamar",
        color = FabPrimary,
    ),
    BubbleAction(
        id    = "messages",
        icon  = Icons.AutoMirrored.Filled.Message,
        label = "Mensajes",
        color = FabPrimary,
    ),
    BubbleAction(
        id    = "settings",
        icon  = Icons.Default.Settings,
        label = "Ajustes",
        color = FabSecondary,
    ),
    BubbleAction(
        id    = "fix",
        icon  = Icons.Default.Build,
        label = "Resolver problema",
        color = StatusWarning,
    ),
    BubbleAction(
        id    = "close",
        icon  = Icons.Default.Close,
        label = "Cerrar",
        color = FabCancel,
    ),
)
//burbuja principal

@Composable
fun FloatingBubble(
    actions: List<BubbleAction> = buildBubbleActions(),
    onAction: (String) -> Unit,
) {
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

    //logo
        Box(
            modifier = Modifier
                .size(64.dp)
                .clickable { isExpanded = !isExpanded }
                .shadow(10.dp, CircleShape) 
                .clip(CircleShape)          
        ) {
            if (isExpanded) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar menú",
                    tint = Color.Red,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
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



// ── Mini-botón de acción ─────────────────────────────────────────────────────

@Composable
private fun BubbleActionButton(
    action: BubbleAction,
    onClick: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick          = onClick,
        containerColor   = action.color,
        contentColor     = Color.White,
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
