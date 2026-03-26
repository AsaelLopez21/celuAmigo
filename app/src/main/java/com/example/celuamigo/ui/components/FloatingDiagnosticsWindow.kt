package com.example.celuamigo.ui.components

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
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

class FloatingDiagnosticsWindow(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
) {
    private var windowManager: WindowManager? = null
    private var floatingView: ComposeView? = null
    private var isShowing = false

    fun show(
        categories: List<ProblemCategory>,
        onCategoryClick: (ProblemCategory) -> Unit,
        onClose: () -> Unit,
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

            setContent {
                CeluamigoTheme {
                    DiagnosticsMainUI(
                        categories       = categories,
                        onCategoryClick  = onCategoryClick,
                        onClose          = {
                            dismiss()
                            onClose()
                        }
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
            floatingView?.let { windowManager?.removeView(it) }
            isShowing = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
private fun DiagnosticsMainUI(
    categories: List<ProblemCategory>,
    onCategoryClick: (ProblemCategory) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.75f)
                .clickable(enabled = false) { },
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "¿Qué necesitas arreglar?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F2937),
                        modifier = Modifier.weight(1f),
                    )

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            "Cerrar",
                            tint = Color(0xFF6B7280),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFE5E7EB), thickness = 1.dp)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(categories) { category ->
                        SimpleProblemCard(
                            category = category,
                            onClick = { onCategoryClick(category) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleProblemCard(
    category: ProblemCategory,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFE5E7EB)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = category.color.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = category.color,
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1F2937),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = category.description,
                    fontSize = 15.sp,
                    color = Color(0xFF6B7280),
                    lineHeight = 20.sp,
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = Color(0xFFD1D5DB),
            )
        }
    }
}

@Composable
fun DiagnosticDetailUI(
    category: ProblemCategory,
    results: List<Pair<String, DiagnosticResult>>,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(category.color)
                .padding(16.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    "Volver",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    category.icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color.White,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = category.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(results) { (title, result) ->
                DiagnosticResultCard(title, result)
            }
        }
    }
}

@Composable
private fun DiagnosticResultCard(
    title: String,
    result: DiagnosticResult,
) {
    val (icon, color, statusText) = when (result) {
        is DiagnosticResult.OK -> Triple(Icons.Default.CheckCircle, StatusOk, "Todo bien")
        is DiagnosticResult.Warning -> Triple(Icons.Default.Warning, StatusWarning, "Atención")
        is DiagnosticResult.Error -> Triple(Icons.Default.Error, StatusError, "Problema")
        is DiagnosticResult.Info -> Triple(Icons.Default.Info, StatusInfo, "Info")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = statusText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = color,
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = when (result) {
                    is DiagnosticResult.OK -> result.message
                    is DiagnosticResult.Warning -> result.message
                    is DiagnosticResult.Error -> result.message
                    is DiagnosticResult.Info -> result.message
                },
                fontSize = 16.sp,
                color = TextPrimary,
            )

            when (result) {
                is DiagnosticResult.Warning, is DiagnosticResult.Error -> {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = color.copy(alpha = 0.3f))
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Solución:",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (result) {
                            is DiagnosticResult.Warning -> result.solution
                            is DiagnosticResult.Error -> result.solution
                            else -> ""
                        },
                        fontSize = 16.sp,
                        color = TextPrimary,
                    )
                }
                else -> {}
            }
        }
    }
}