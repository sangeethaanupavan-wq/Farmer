package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OrderStatus
import com.example.data.local.VerificationStatus
import com.example.ui.theme.*

fun resolveBundledImage(imageKey: String): Int = when (imageKey) {
    "fruits" -> R.drawable.img_produce_fruits_1798182465706
    "grains", "pulses", "spices", "dairy" -> R.drawable.img_produce_grains_1798182463005
    "hero" -> R.drawable.img_hero_farm_1798182465022
    else -> R.drawable.img_produce_veg_1798182465028
}

@Composable
fun ProduceImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val isUri = imageKey.startsWith("content://") || imageKey.startsWith("file://") || imageKey.startsWith("http")
    val model: Any = if (isUri) Uri.parse(imageKey) else resolveBundledImage(imageKey)
    val fallbackRes = if (isUri) R.drawable.img_produce_veg_1798182465028 else resolveBundledImage(imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun NoDeliveryBanner(
    text: String = "No Home Delivery • Direct Farm Pickup Only",
    modifier: Modifier = Modifier
) {
    Surface(
        color = SoftHarvest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Agriculture,
                contentDescription = null,
                tint = EarthyBrown,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = EarthyBrown
            )
        }
    }
}

@Composable
fun DemoChip(label: String = "DEMO", modifier: Modifier = Modifier) {
    Surface(
        color = SoftClay,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = EarthyBrown,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatusBadge(
    status: String,
    kannada: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        OrderStatus.BOOKING_REQUESTED -> SoftHarvest to HarvestGold
        OrderStatus.ACCEPTED -> SoftBlue to StatusBlue
        OrderStatus.PREPARING_ORDER -> SoftClay to EarthyBrown
        OrderStatus.READY_FOR_PICKUP -> SoftSage to ForestGreen
        OrderStatus.CUSTOMER_ON_THE_WAY -> SoftBlue to StatusBlue
        OrderStatus.CUSTOMER_ARRIVED -> ForestGreen to PureWhite
        OrderStatus.ORDER_COLLECTED -> MistSage to LeafGreen
        OrderStatus.CANCELLED -> SoftCrimson to StatusCrimson
        VerificationStatus.VERIFIED -> SoftSage to ForestGreen
        VerificationStatus.PENDING -> SoftHarvest to HarvestGold
        VerificationStatus.REJECTED -> SoftCrimson to StatusCrimson
        "SUCCESS", "AGMARKNET_LIVE" -> SoftSage to ForestGreen
        "UNCONFIGURED", "DEMO_REFERENCE" -> SoftHarvest to HarvestGold
        "FAILED" -> SoftCrimson to StatusCrimson
        else -> WarmLinen to CharcoalText
    }
    val text = when (status) {
        OrderStatus.BOOKING_REQUESTED,
        OrderStatus.ACCEPTED,
        OrderStatus.PREPARING_ORDER,
        OrderStatus.READY_FOR_PICKUP,
        OrderStatus.CUSTOMER_ON_THE_WAY,
        OrderStatus.CUSTOMER_ARRIVED,
        OrderStatus.ORDER_COLLECTED,
        OrderStatus.CANCELLED -> if (kannada) OrderStatus.labelKn(status) else OrderStatus.labelEn(status)
        "AGMARKNET_LIVE" -> "LIVE"
        "DEMO_REFERENCE" -> "DEMO REF"
        "MANUAL_ADMIN" -> "MANUAL"
        else -> status.replace("_", " ")
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color = ForestGreen,
    containerColor: Color = PureWhite,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LanguageTogglePill(
    currentLang: String,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isEn = currentLang != "kn"
            Surface(
                color = if (isEn) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onToggle("en") }
                    .testTag("lang_en_button")
            ) {
                Text(
                    text = "EN",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isEn) PureWhite else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Surface(
                color = if (!isEn) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onToggle("kn") }
                    .testTag("lang_kn_button")
            ) {
                Text(
                    text = "ಕನ್ನಡ",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (!isEn) PureWhite else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun GoogleMapsButton(
    label: String = "View Farm Location",
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = LeafGreen,
            contentColor = PureWhite
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .heightIn(min = height)
            .testTag("view_farm_location_button")
    ) {
        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String = "Cancel",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) ButtonDefaults.buttonColors(
                    containerColor = StatusCrimson,
                    contentColor = PureWhite
                ) else ButtonDefaults.buttonColors()
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        }
    )
}
