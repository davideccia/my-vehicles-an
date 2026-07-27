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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.currencySymbol
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.ui.dialog.iconVectorForKey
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.reminder_overdue_alert_banner),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
internal fun ReminderReportCard(
    reminder: VehicleServiceReminder,
    vehicleName: String,
    vehicleColor: String,
    plate: String?,
    serviceType: VehicleServiceType?,
    lastService: ServiceTypeLastService?,
    settings: AppSettings,
    currentOdometer: Long,
    lastServiceOdometer: Long,
    recommendedOdometer: Long,
    progress: Float,
    isOverdue: Boolean,
) {
    val cardColors = if (isOverdue) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    } else {
        CardDefaults.cardColors()
    }
    val onCardColor = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSurface
    val onCardVariant = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.onSurfaceVariant
    val statusText = if (isOverdue) {
        stringResource(R.string.reminder_overdue_by, currentOdometer - recommendedOdometer)
    } else {
        stringResource(R.string.reminder_remaining, recommendedOdometer - currentOdometer)
    }

    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(rememberVehicleColor(vehicleColor))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    serviceType?.let {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVectorForKey(it.icon),
                                contentDescription = null,
                                tint = if (isOverdue) MaterialTheme.colorScheme.error
                                       else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = serviceType?.label ?: vehicleName,
                        style = MaterialTheme.typography.titleMedium,
                        color = onCardColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                val vehicleLabel = buildString {
                    append(vehicleName)
                    plate?.let { append(" ($it)") }
                    append(" · ")
                    append(stringResource(R.string.reminder_every_km, reminder.every))
                }
                Text(
                    text = vehicleLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = onCardVariant
                )

                if (lastService?.lastDate != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    val lastInfo = buildString {
                        append(stringResource(R.string.reminder_last_service_prefix))
                        append(" ")
                        append(settings.formatDate(lastService.lastDate))
                        lastService.lastAmount?.let { append(" · ${settings.currencySymbol()}${"%.2f".format(it)}") }
                    }
                    Text(
                        text = lastInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = onCardVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ReminderOdometerLabel(
                        label = stringResource(R.string.reminder_odometer_current),
                        value = currentOdometer,
                        color = onCardVariant
                    )
                    ReminderOdometerLabel(
                        label = stringResource(R.string.reminder_odometer_last_service),
                        value = lastServiceOdometer,
                        color = onCardVariant
                    )
                    ReminderOdometerLabel(
                        label = stringResource(R.string.reminder_odometer_recommended),
                        value = recommendedOdometer,
                        color = if (isOverdue) MaterialTheme.colorScheme.error else onCardVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
internal fun ReminderOdometerLabel(label: String, value: Long, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(text = "$value km", style = MaterialTheme.typography.labelMedium, color = color)
    }
}
