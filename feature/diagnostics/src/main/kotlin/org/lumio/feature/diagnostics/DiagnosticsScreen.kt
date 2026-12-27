package org.lumio.feature.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import org.lumio.core.designsystem.component.screen.LumioScreen
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import javax.inject.Inject

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    val exporter: DiagnosticsExporter,
) : ViewModel()

@Composable
fun DiagnosticsRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    mediaItemId: String? = null,
    viewModel: DiagnosticsViewModel = hiltViewModel(),
) {
    var reportText by remember { mutableStateOf("Generating diagnostic report...") }

    LaunchedEffect(mediaItemId) {
        reportText = viewModel.exporter.generateRedactedReport(mediaItemId)
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    DiagnosticsScreen(
        reportText = reportText,
        onBackClick = onBackClick,
        onShareReport = {
            val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, reportText)
                putExtra(android.content.Intent.EXTRA_TITLE, "Lumio Diagnostic Report")
            }
            val shareIntent = android.content.Intent.createChooser(sendIntent, "Export Diagnostic Report")
            context.startActivity(shareIntent)
        },
        modifier = modifier,
    )
}

@Composable
fun DiagnosticsScreen(
    reportText: String,
    onBackClick: () -> Unit,
    onShareReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LumioScreen(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        LumioTopBar(
            title = "Playback Diagnostics",
            subtitle = "Privacy-Redacted Technical Log",
            onBackClick = onBackClick,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(LumioTheme.spacing.marginMobile),
        ) {
            Button(
                onClick = onShareReport,
                colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Export Redacted Report")
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(LumioTheme.colors.surfaceContainer)
                    .padding(LumioTheme.spacing.space12)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = reportText,
                    style = LumioTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                )
            }
        }
    }
}
}
