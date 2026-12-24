package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BoutiqueFilter
import com.example.data.FormatUtils
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightAzure
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MediumBlue
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PaleAzure
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SoftSkyBlue
import com.example.ui.theme.SteelBlueText
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import kotlin.math.max

@Composable
fun BoutiqueFilterBar(
    selected: BoutiqueFilter,
    b1Name: String,
    b2Name: String,
    onSelect: (BoutiqueFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            BoutiqueFilter.ALL to "Toutes",
            BoutiqueFilter.B1 to b1Name,
            BoutiqueFilter.B2 to b2Name
        ).forEach { (filter, label) ->
            val isSelected = selected == filter
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(filter) },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                modifier = Modifier.testTag("boutique_filter_${filter.code}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NavyBlue,
                    selectedLabelColor = PureWhite,
                    containerColor = IceBlue,
                    labelColor = NavyBlue
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = BorderBlue,
                    selectedBorderColor = NavyBlue
                )
            )
        }
    }
}

@Composable
fun NimbaKpiCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) RoyalBlue else IceBlue
        ),
        border = if (highlighted) null else BorderStroke(1.dp, PaleAzure)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (highlighted) SkyBlueLight else SteelBlueText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (highlighted) NavyBlue.copy(alpha = 0.35f) else SkyBlueLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (highlighted) PureWhite else RoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = if (highlighted) PureWhite else NavyBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlighted) SkyBlueLight else SteelBlueText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NimbaBadge(
    text: String,
    strong: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (strong) NavyBlue else SkyBlueLight,
        border = if (strong) null else BorderStroke(1.dp, PaleAzure)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (strong) PureWhite else RoyalBlue,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun NimbaEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_state_1798112619823)
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_state_1798112619823,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier
                .size(148.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Fit
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = NavyBlue,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SteelBlueText,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun DualBoutiqueBarChart(
    b1Label: String,
    b2Label: String,
    b1Revenue: Double,
    b2Revenue: Double,
    b1Expenses: Double,
    b2Expenses: Double,
    currency: String,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1.0, listOf(b1Revenue, b2Revenue, b1Expenses, b2Expenses).maxOrNull() ?: 1.0)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderBlue)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Performance comparée des boutiques",
                style = MaterialTheme.typography.titleMedium,
                color = NavyBlue
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = RoyalBlue, label = "Chiffre d'affaires")
                LegendDot(color = SoftSkyBlue, label = "Dépenses")
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val barW = size.width / 8f
                val maxH = size.height - 16f
                val baseline = size.height - 4f

                // Baseline & gridlines
                for (i in 0..2) {
                    val y = baseline - (maxH * i / 2f)
                    drawLine(color = IceBlue, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 2f)
                }

                // Boutique 1
                val b1RevH = ((b1Revenue / maxVal) * maxH).toFloat().coerceAtLeast(if (b1Revenue > 0) 6f else 2f)
                val b1ExpH = ((b1Expenses / maxVal) * maxH).toFloat().coerceAtLeast(if (b1Expenses > 0) 6f else 2f)
                drawRoundRect(
                    color = RoyalBlue,
                    topLeft = Offset(barW * 1.1f, baseline - b1RevH),
                    size = Size(barW * 0.9f, b1RevH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = SoftSkyBlue,
                    topLeft = Offset(barW * 2.15f, baseline - b1ExpH),
                    size = Size(barW * 0.9f, b1ExpH),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // Boutique 2
                val b2RevH = ((b2Revenue / maxVal) * maxH).toFloat().coerceAtLeast(if (b2Revenue > 0) 6f else 2f)
                val b2ExpH = ((b2Expenses / maxVal) * maxH).toFloat().coerceAtLeast(if (b2Expenses > 0) 6f else 2f)
                drawRoundRect(
                    color = NavyBlue,
                    topLeft = Offset(barW * 4.95f, baseline - b2RevH),
                    size = Size(barW * 0.9f, b2RevH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = PaleAzure,
                    topLeft = Offset(barW * 6.0f, baseline - b2ExpH),
                    size = Size(barW * 0.9f, b2ExpH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(b1Label, style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Text(
                        FormatUtils.money(b1Revenue, currency),
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = RoyalBlue
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(b2Label, style = MaterialTheme.typography.labelMedium, color = NavyBlue)
                    Text(
                        FormatUtils.money(b2Revenue, currency),
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = NavyBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = SteelBlueText)
    }
}

@Composable
fun RevenueTrendChart(
    labels: List<String>,
    values: List<Double>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1.0, values.maxOrNull() ?: 1.0)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderBlue)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Tendance des ventes (7 jours)", style = MaterialTheme.typography.titleMedium, color = NavyBlue)
                Text(
                    FormatUtils.compactNumber(values.sum()) + " $currency",
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    color = RoyalBlue,
                    fontWeight = FontWeight.Bold
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                if (values.isEmpty()) return@Canvas
                val padX = 18f
                val padTop = 14f
                val chartW = size.width - padX * 2
                val chartH = size.height - padTop - 10f
                val step = if (values.size > 1) chartW / (values.size - 1) else chartW

                val points = values.mapIndexed { i, v ->
                    val x = padX + i * step
                    val y = padTop + chartH - ((v / maxVal) * chartH).toFloat()
                    Offset(x, y)
                }

                // Grid lines
                for (i in 0..2) {
                    val y = padTop + (chartH * i / 2f)
                    drawLine(color = IceBlue, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 2f)
                }

                val fillPath = Path().apply {
                    moveTo(points.first().x, size.height - 6f)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, size.height - 6f)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(RoyalBlue.copy(alpha = 0.25f), Color.Transparent))
                )

                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = strokePath,
                    color = RoyalBlue,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
                points.forEach { pt ->
                    drawCircle(color = PureWhite, radius = 8f, center = pt)
                    drawCircle(color = NavyBlue, radius = 5f, center = pt)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEach { lbl ->
                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = SteelBlueText)
                }
            }
        }
    }
}

@Composable
fun ExpenseBreakdownBars(
    entries: List<Pair<String, Double>>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1.0, entries.maxOfOrNull { it.second } ?: 1.0)
    val blues = listOf(NavyBlue, RoyalBlue, MediumBlue, BrightAzure, SoftSkyBlue, PaleAzure)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEachIndexed { idx, (label, amount) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = NavyBlue, fontWeight = FontWeight.Medium)
                    Text(FormatUtils.money(amount, currency), fontFamily = JetBrainsMono, fontSize = 12.sp, color = RoyalBlue)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(IceBlue)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((amount / maxVal).toFloat().coerceIn(0.02f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(blues[idx % blues.size])
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeScannerDialog(
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var manualCode by remember { mutableStateOf("") }
    var detected by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp)),
            color = PureWhite,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = RoyalBlue)
                        Text("Scanner code-barres", style = MaterialTheme.typography.titleLarge, color = NavyBlue)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("scanner_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = NavyBlue)
                    }
                }

                if (hasCameraPerm) {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    val scanner = remember { BarcodeScanning.getClient() }
                    DisposableEffect(Unit) {
                        onDispose {
                            executor.shutdown()
                            scanner.close()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(DeepNavy),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(executor) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null && !detected) {
                                            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                            scanner.process(input)
                                                .addOnSuccessListener { barcodes ->
                                                    val code = barcodes.firstOrNull()?.rawValue
                                                    if (!code.isNullOrBlank() && !detected) {
                                                        detected = true
                                                        onBarcodeScanned(code)
                                                    }
                                                }
                                                .addOnCompleteListener { imageProxy.close() }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }
                                    try {
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analysis
                                        )
                                    } catch (_: Exception) {
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Cadre viseur bleu
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(110.dp)
                                .background(Color.Transparent)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRoundRect(
                                    color = SoftSkyBlue,
                                    style = Stroke(width = 6f),
                                    cornerRadius = CornerRadius(18f, 18f)
                                )
                                drawLine(
                                    color = PureWhite,
                                    start = Offset(12f, size.height / 2f),
                                    end = Offset(size.width - 12f, size.height / 2f),
                                    strokeWidth = 3f
                                )
                            }
                        }
                    }
                    Text(
                        "Placez le code-barres dans le cadre bleu pour une détection automatique.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelBlueText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = IceBlue),
                        border = BorderStroke(1.dp, PaleAzure),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Autorisez la caméra pour scanner instantanément les codes-barres des produits.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NavyBlue,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { launcher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.testTag("grant_camera_button")
                            ) {
                                Text("Autoriser la caméra")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    label = { Text("Ou saisir le code-barres manuellement") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_barcode_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Annuler")
                    }
                    Button(
                        onClick = { if (manualCode.isNotBlank()) onBarcodeScanned(manualCode.trim()) },
                        enabled = manualCode.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("confirm_barcode_button")
                    ) {
                        Text("Valider")
                    }
                }
            }
        }
    }
}

@Composable
fun PinUnlockDialog(
    onVerify: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = PureWhite) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(SkyBlueLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(26.dp))
                }
                Text("Espace Propriétaire protégé", style = MaterialTheme.typography.titleLarge, color = NavyBlue)
                Text(
                    "Saisissez votre code PIN pour accéder aux paramètres sensibles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelBlueText,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 8) {
                            pin = it.filter(Char::isDigit)
                            invalid = false
                        }
                    },
                    label = { Text("Code PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = invalid,
                    supportingText = if (invalid) ({ Text("Code PIN incorrect.", color = DeepNavy) }) else null,
                    modifier = Modifier.fillMaxWidth().testTag("owner_pin_input")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Annuler") }
                    Button(
                        onClick = {
                            val ok = onVerify(pin)
                            if (!ok) invalid = true
                        },
                        enabled = pin.length >= 4,
                        modifier = Modifier.weight(1f).testTag("owner_pin_confirm_button")
                    ) { Text("Déverrouiller") }
                }
            }
        }
    }
}
