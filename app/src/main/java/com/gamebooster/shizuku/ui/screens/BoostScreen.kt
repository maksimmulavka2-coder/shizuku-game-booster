package com.gamebooster.shizuku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gamebooster.shizuku.R
import com.gamebooster.shizuku.boost.BoostManager
import com.gamebooster.shizuku.boost.Tweak
import com.gamebooster.shizuku.shizuku.ShizukuManager

@Composable
fun BoostScreen(
    status: ShizukuManager.Status,
    boostState: BoostManager.BoostState,
    tweaks: List<Tweak>,
    enabledTweaks: Set<String>,
    busy: Boolean,
    onToggleBoost: () -> Unit,
    onToggleTweak: (String, Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenGuide: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusCard(
            status = status,
            onRequestPermission = onRequestPermission,
            onOpenGuide = onOpenGuide
        )

        Card {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.boost_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(
                            if (boostState.active) R.string.boost_on else R.string.boost_off
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                } else {
                    Switch(
                        checked = boostState.active,
                        onCheckedChange = { onToggleBoost() },
                        enabled = status == ShizukuManager.Status.READY
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.tweaks_section),
            style = MaterialTheme.typography.titleSmall
        )

        tweaks.forEach { tweak ->
            TweakRow(
                tweak = tweak,
                checked = tweak.id in enabledTweaks,
                error = boostState.errors[tweak.id],
                onToggleTweak = onToggleTweak
            )
        }
    }
}

@Composable
private fun StatusCard(
    status: ShizukuManager.Status,
    onRequestPermission: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val titleRes: Int
    val descRes: Int
    val indicatorColor: Color
    when (status) {
        ShizukuManager.Status.NOT_RUNNING -> {
            titleRes = R.string.status_not_running_title
            descRes = R.string.status_not_running_desc
            indicatorColor = MaterialTheme.colorScheme.error
        }
        ShizukuManager.Status.NO_PERMISSION -> {
            titleRes = R.string.status_no_permission_title
            descRes = R.string.status_no_permission_desc
            indicatorColor = Color(0xFFFBBF24)
        }
        ShizukuManager.Status.READY -> {
            titleRes = R.string.status_ready_title
            descRes = R.string.status_ready_desc
            indicatorColor = MaterialTheme.colorScheme.primary
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                )
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = stringResource(descRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            when (status) {
                ShizukuManager.Status.NOT_RUNNING ->
                    OutlinedButton(onClick = onOpenGuide) {
                        Text(stringResource(R.string.action_open_guide))
                    }
                ShizukuManager.Status.NO_PERMISSION ->
                    Button(onClick = onRequestPermission) {
                        Text(stringResource(R.string.action_grant))
                    }
                ShizukuManager.Status.READY -> Unit
            }
        }
    }
}

@Composable
private fun TweakRow(
    tweak: Tweak,
    checked: Boolean,
    error: String?,
    onToggleTweak: (String, Boolean) -> Unit
) {
    Card {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked && tweak.isSupported,
                onCheckedChange = { onToggleTweak(tweak.id, it) },
                enabled = tweak.isSupported
            )
            Column(modifier = Modifier.padding(end = 12.dp)) {
                Text(
                    text = stringResource(tweak.titleRes),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(tweak.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!tweak.isSupported) {
                    Text(
                        text = stringResource(
                            R.string.tweak_requires_api,
                            androidVersionName(tweak.minApi)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (error != null) {
                    Text(
                        text = stringResource(R.string.tweak_failed, error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun androidVersionName(api: Int): String = when (api) {
    27 -> "8.1"
    28 -> "9"
    29 -> "10"
    30 -> "11"
    else -> "8.0"
}
