package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BossGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class QuickTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isActive: Boolean,
    val activeColor: Color,
    val onClick: () -> Unit
)

@Composable
fun QuickActionGrid(
    isTorchOn: Boolean,
    volumePercent: Int,
    onToggleTorch: () -> Unit,
    onOpenHotspot: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenDialer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = listOf(
        QuickTile(
            id = "hotspot",
            title = "Hotspot",
            subtitle = "Tethering",
            icon = Icons.Default.WifiTethering,
            isActive = true,
            activeColor = BossGold,
            onClick = onOpenHotspot
        ),
        QuickTile(
            id = "torch",
            title = "Flashlight",
            subtitle = if (isTorchOn) "Active ON" else "Off",
            icon = if (isTorchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
            isActive = isTorchOn,
            activeColor = NeonCyan,
            onClick = onToggleTorch
        ),
        QuickTile(
            id = "volume",
            title = "Volume",
            subtitle = "$volumePercent%",
            icon = if (volumePercent == 0) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
            isActive = volumePercent > 0,
            activeColor = ElectricBlue,
            onClick = onToggleMute
        ),
        QuickTile(
            id = "wifi",
            title = "Wi-Fi",
            subtitle = "Settings",
            icon = Icons.Default.Wifi,
            isActive = true,
            activeColor = NeonCyan,
            onClick = onOpenWifi
        ),
        QuickTile(
            id = "bluetooth",
            title = "Bluetooth",
            subtitle = "Wireless",
            icon = Icons.Default.Bluetooth,
            isActive = true,
            activeColor = ElectricBlue,
            onClick = onOpenBluetooth
        ),
        QuickTile(
            id = "camera",
            title = "Camera",
            subtitle = "Quick Capture",
            icon = Icons.Default.CameraAlt,
            isActive = true,
            activeColor = BossGold,
            onClick = onOpenCamera
        ),
        QuickTile(
            id = "phone",
            title = "Phone",
            subtitle = "Dial & Calls",
            icon = Icons.Default.Call,
            isActive = true,
            activeColor = StatusSuccess,
            onClick = onOpenDialer
        )
    )

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text(
                text = "DEVICE CONTROL TILES",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = TextSecondary
                )
            )
            Text(
                text = "1-Tap Direct",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = NeonCyan,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            tiles.take(4).forEach { tile ->
                QuickActionItem(
                    tile = tile,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            tiles.drop(4).forEach { tile ->
                QuickActionItem(
                    tile = tile,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun QuickActionItem(
    tile: QuickTile,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (tile.isActive && tile.id == "torch") tile.activeColor.copy(alpha = 0.2f)
                else SurfaceCard
            )
            .border(
                1.dp,
                if (tile.isActive && tile.id == "torch") tile.activeColor
                else SurfaceCardBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = tile.onClick)
            .padding(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(tile.activeColor.copy(alpha = 0.15f))
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = tile.activeColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = tile.title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                ),
                maxLines = 1
            )

            Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (tile.isActive && tile.id == "torch") tile.activeColor else TextSecondary,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
    }
}
