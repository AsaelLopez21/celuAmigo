package com.example.celuamigo.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import com.example.celuamigo.models.DiagnosticResult
import com.example.celuamigo.models.ProblemCategory
import com.example.celuamigo.ui.theme.*

/**
 * Ventana que muestra los detalles y resultados de un diagnóstico específico.
 */
class FloatingDiagnosticDetailWindow(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModelStoreOwner: ViewModelStoreOwner,
    savedStateRegistryOwner: SavedStateRegistryOwner,
) : BaseFloatingWindow(context, lifecycleOwner, viewModelStoreOwner, savedStateRegistryOwner) {

    fun show(
        category: ProblemCategory,
        results: List<Pair<String, DiagnosticResult>>,
        onBack: () -> Unit,
        onOpenInternalDialer: () -> Unit,
    ) {
        showInternal {
            DiagnosticDetailContent(
                category = category,
                results  = results,
                onBack   = {
                    dismiss()
                    onBack()
                },
                onOpenInternalDialer = onOpenInternalDialer
            )
        }
    }
}

@Composable
private fun DiagnosticDetailContent(
    category: ProblemCategory,
    results: List<Pair<String, DiagnosticResult>>,
    onBack: () -> Unit,
    onOpenInternalDialer: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .clickable(enabled = false) { },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            "Volver",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Text(
                        text = category.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(results) { (title, result) ->
                        DiagnosticResultCard(title, result, onOpenInternalDialer)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticResultCard(
    title: String,
    result: DiagnosticResult,
    onOpenInternalDialer: () -> Unit,
) {
    val (iconColor, statusIcon) = when (result) {
        is DiagnosticResult.OK -> Pair(StatusOk, Icons.Default.CheckCircle)
        is DiagnosticResult.Warning -> Pair(StatusWarning, Icons.Default.Warning)
        is DiagnosticResult.Error -> Pair(StatusError, Icons.Default.Error)
        is DiagnosticResult.Info -> Pair(StatusInfo, Icons.Default.Info)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = iconColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        statusIcon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(Modifier.width(16.dp))

                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            val message = when (result) {
                is DiagnosticResult.OK -> result.message
                is DiagnosticResult.Warning -> result.message
                is DiagnosticResult.Error -> result.message
                is DiagnosticResult.Info -> result.message
            }

            Text(
                text = message,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp,
            )

            // Acciones
            val actions = getActionsFromResult(result)
            if (actions.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                actions.forEach { action ->
                    DiagnosticActionButton(action.first, action.second, onOpenInternalDialer)
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Solución
            val solution = when (result) {
                is DiagnosticResult.Warning -> result.solution
                is DiagnosticResult.Error -> result.solution
                else -> null
            }

            if (solution != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Cómo solucionarlo:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = solution,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp,
                )
            }
        }
    }
}

private fun getActionsFromResult(result: DiagnosticResult): List<Pair<String, String>> {
    val list = mutableListOf<Pair<String, String>>()
    when (result) {
        is DiagnosticResult.Warning -> {
            result.actionLabel?.let { label -> result.actionIntent?.let { intent -> list.add(label to intent) } }
            result.secondaryActionLabel?.let { label -> result.secondaryActionIntent?.let { intent -> list.add(label to intent) } }
        }
        is DiagnosticResult.Error -> {
            result.actionLabel?.let { label -> result.actionIntent?.let { intent -> list.add(label to intent) } }
            result.secondaryActionLabel?.let { label -> result.secondaryActionIntent?.let { intent -> list.add(label to intent) } }
        }
        is DiagnosticResult.Info -> {
            result.actionLabel?.let { label -> result.actionIntent?.let { intent -> list.add(label to intent) } }
            result.secondaryActionLabel?.let { label -> result.secondaryActionIntent?.let { intent -> list.add(label to intent) } }
        }
        else -> {}
    }
    return list
}

@Composable
private fun DiagnosticActionButton(
    label: String,
    intentString: String,
    onOpenInternalDialer: () -> Unit
) {
    val context = LocalContext.current
    Button(
        onClick = {
            if (intentString == "internal:dialer") {
                onOpenInternalDialer()
            } else {
                try {
                    val intent = if (intentString.startsWith("market://") || intentString.startsWith("https://") || intentString.startsWith("tel:")) {
                        Intent(Intent.ACTION_VIEW, Uri.parse(intentString))
                    } else {
                        Intent(intentString)
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Icon(
            imageVector = if (intentString == "internal:dialer") Icons.Default.Call else Icons.Default.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Bold)
    }
}
