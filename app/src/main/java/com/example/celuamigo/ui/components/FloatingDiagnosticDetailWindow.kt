package com.example.celuamigo.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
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
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.celuamigo.models.DiagnosticResult
import com.example.celuamigo.models.ProblemCategory
import com.example.celuamigo.ui.theme.*

class FloatingDiagnosticDetailWindow(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
) {
    private var windowManager: WindowManager? = null
    private var floatingView: ComposeView? = null
    private var isShowing = false

    fun show(
        category: ProblemCategory,
        results: List<Pair<String, DiagnosticResult>>,
        onBack: () -> Unit,
        onOpenInternalDialer: () -> Unit,
    ) {
        if (isShowing) return

        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }

        floatingView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

            setContent {
                val prefs = remember { context.getSharedPreferences("celuamigo_prefs", Context.MODE_PRIVATE) }
                val darkTheme = prefs.getBoolean("dark_theme", false)

                CeluamigoTheme(darkTheme = darkTheme) {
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

        try {
            windowManager?.addView(floatingView, params)
            isShowing = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun dismiss() {
        if (!isShowing) return
        try {
            floatingView?.let { view ->
                if (view.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(view)
                }
            }
            floatingView = null
            isShowing = false
        } catch (e: Exception) {
            e.printStackTrace()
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
                        SimpleResultCard(title, result, onOpenInternalDialer)
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleResultCard(
    title: String,
    result: DiagnosticResult,
    onOpenInternalDialer: () -> Unit,
) {
    val context = LocalContext.current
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = when (result) {
                    is DiagnosticResult.OK -> result.message
                    is DiagnosticResult.Warning -> result.message
                    is DiagnosticResult.Error -> result.message
                    is DiagnosticResult.Info -> result.message
                },
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp,
            )

            // accion
            val actionLabel = when(result) {
                is DiagnosticResult.Warning -> result.actionLabel
                is DiagnosticResult.Error -> result.actionLabel
                is DiagnosticResult.Info -> result.actionLabel
                else -> null
            }
            val actionIntent = when(result) {
                is DiagnosticResult.Warning -> result.actionIntent
                is DiagnosticResult.Error -> result.actionIntent
                is DiagnosticResult.Info -> result.actionIntent
                else -> null
            }

            // accion secundaria
            val secondaryActionLabel = when(result) {
                is DiagnosticResult.Warning -> result.secondaryActionLabel
                is DiagnosticResult.Error -> result.secondaryActionLabel
                is DiagnosticResult.Info -> result.secondaryActionLabel
                else -> null
            }
            val secondaryActionIntent = when(result) {
                is DiagnosticResult.Warning -> result.secondaryActionIntent
                is DiagnosticResult.Error -> result.secondaryActionIntent
                is DiagnosticResult.Info -> result.secondaryActionIntent
                else -> null
            }

            if (actionLabel != null && actionIntent != null) {
                Spacer(Modifier.height(16.dp))
                ActionButton(actionLabel, actionIntent, onOpenInternalDialer)
            }

            if (secondaryActionLabel != null && secondaryActionIntent != null) {
                Spacer(Modifier.height(8.dp))
                ActionButton(secondaryActionLabel, secondaryActionIntent, onOpenInternalDialer)
            }

            when (result) {
                is DiagnosticResult.Warning, is DiagnosticResult.Error -> {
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
                        text = when (result) {
                            is DiagnosticResult.Warning -> result.solution
                            is DiagnosticResult.Error -> result.solution
                            else -> ""
                        },
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp,
                    )
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun ActionButton(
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
