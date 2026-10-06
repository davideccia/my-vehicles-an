package com.davideccia.myvehicles.ui.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.util.formatDate
import com.davideccia.myvehicles.util.CURRENCY_SYMBOL
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.component.iconVectorForKey
import com.davideccia.myvehicles.ui.component.Notice
import com.davideccia.myvehicles.ui.component.StatusBadge
import com.davideccia.myvehicles.ui.component.SurfaceCard
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.ui.theme.accent
import com.davideccia.myvehicles.ui.theme.container
import com.davideccia.myvehicles.ui.theme.content
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor
import androidx.compose.foundation.layout.IntrinsicSize

internal fun computeReminderProgress(
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
    reminder: VehicleServiceReminder,
): ReminderProgressData {
    val currentOdometer = maxOf(
        maxRefuelOdometerByVehicle.find { it.vehicleId == reminder.vehicleId }?.maxOdometer ?: 0L,
        maxServiceOdometerByVehicle.find { it.vehicleId == reminder.vehicleId }?.maxOdometer ?: 0L
    )
    val lastServiceOdometer = lastServiceByVehicleAndType
        .find { it.vehicleId == reminder.vehicleId && it.vehicleServiceTypeId == reminder.vehicleServiceTypeId }
        ?.lastOdometer ?: 0L
    val recommendedOdometer = lastServiceOdometer + reminder.every
    val isOverdue = currentOdometer >= recommendedOdometer
    val progress = if (reminder.every > 0) {
        ((currentOdometer - lastServiceOdometer).toFloat() / reminder.every.toFloat()).coerceIn(0f, 1f)
    } else 1f
    return ReminderProgressData(currentOdometer, lastServiceOdometer, recommendedOdometer, isOverdue, progress)
}

internal data class ReminderProgressData(
    val currentOdometer: Long,
    val lastServiceOdometer: Long,
    val recommendedOdometer: Long,
    val isOverdue: Boolean,
    val progress: Float,
)

@Composable
internal fun OverdueBanner(modifier: Modifier = Modifier) {
    Notice(
        message = stringResource(R.string.reminder_overdue_alert_banner),
        tone = SemanticTone.Error,
        icon = Icons.Default.Warning,
        modifier = modifier,
    )
}

@Composable
internal fun ReminderReportCard(
    reminder: VehicleServiceReminder,
    vehicleName: String,
    vehicleColor: String,
    plate: String?,
    serviceType: VehicleServiceType?,
    lastService: ServiceTypeLastService?,
    currentOdometer: Long,
    lastServiceOdometer: Long,
    recommendedOdometer: Long,
    progress: Float,
    isOverdue: Boolean,
) {
    val onCardColor = MaterialTheme.colorScheme.onSurface
    val onCardVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val errorAccent = SemanticTone.Error.accent
    val statusText = if (isOverdue) {
        stringResource(R.string.reminder_overdue_by, currentOdometer - recommendedOdometer)
    } else {
        stringResource(R.string.reminder_remaining, recommendedOdometer - currentOdometer)
    }

    SurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        accent = if (isOverdue) errorAccent else null,
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(Defaults.AccentBarWidth)
                    .fillMaxHeight()
                    .background(rememberVehicleColor(vehicleColor))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Defaults.ContentPadding)
                    .padding(vertical = Defaults.ItemSpacing),
                verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall),
            ) {
                // Header: service icon + service type + vehicle
                Row(verticalAlignment = Alignment.CenterVertically) {
                    serviceType?.let {
                        val iconTone = if (isOverdue) SemanticTone.Error else SemanticTone.Primary
                        Box(
                            modifier = Modifier
                                .size(Defaults.PillHeight)
                                .clip(CircleShape)
                                .background(iconTone.container),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVectorForKey(it.icon),
                                contentDescription = null,
                                tint = if (isOverdue) errorAccent else iconTone.content,
                                modifier = Modifier.size(Defaults.IconSizeSmall)
                            )
                        }
                        Spacer(modifier = Modifier.width(Defaults.ContentPaddingSmall))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = serviceType?.label ?: vehicleName,
                            style = MaterialTheme.typography.titleMedium,
                            color = onCardColor,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = buildString {
                                append(vehicleName)
                                plate?.let { append(" ($it)") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = onCardVariant
                        )
                    }
                }

                // Status + interval
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusBadge(
                        text = statusText,
                        tone = if (isOverdue) SemanticTone.Error else SemanticTone.Neutral,
                    )
                    Text(
                        text = stringResource(R.string.reminder_every_km, reminder.every),
                        style = MaterialTheme.typography.labelMedium,
                        color = onCardVariant
                    )
                }

                // Progress: last service -> current -> recommended
                Column(verticalArrangement = Arrangement.spacedBy(Defaults.SpacingSmall)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Defaults.ProgressBarHeight),
                        color = if (isOverdue) errorAccent else MaterialTheme.colorScheme.primary,
                        trackColor = if (isOverdue) SemanticTone.Error.container
                        else SemanticTone.Neutral.container
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReminderOdometerLabel(
                            label = stringResource(R.string.reminder_odometer_last_service),
                            value = lastServiceOdometer,
                            color = onCardVariant
                        )
                        ReminderOdometerLabel(
                            label = stringResource(R.string.reminder_odometer_current),
                            value = currentOdometer,
                            color = onCardColor
                        )
                        ReminderOdometerLabel(
                            label = stringResource(R.string.reminder_odometer_recommended),
                            value = recommendedOdometer,
                            color = if (isOverdue) errorAccent else onCardVariant
                        )
                    }
                }

                if (lastService?.lastDate != null) {
                    HorizontalDivider()
                    Text(
                        text = buildString {
                            append(stringResource(R.string.reminder_last_service_prefix))
                            append(" ")
                            append(lastService.lastDate.formatDate())
                            lastService.lastAmount?.let { append(" · ${CURRENCY_SYMBOL}${"%.2f".format(it)}") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = onCardVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReminderOdometerLabel(label: String, value: Long, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(
            text = stringResource(R.string.unit_km, value),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}
