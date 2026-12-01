package com.davideccia.myvehicles.ui.report

import com.davideccia.myvehicles.ui.component.ColorDot
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor

/**
 * Indexes the odometer projections once so per-reminder lookups in lazy items are O(1)
 * instead of three linear scans per item.
 */
internal class ReminderOdometers(
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
) {
    private val maxRefuel = maxRefuelOdometerByVehicle.associate { it.vehicleId to it.maxOdometer }
    private val maxService = maxServiceOdometerByVehicle.associate { it.vehicleId to it.maxOdometer }
    private val lastService = lastServiceByVehicleAndType.associateBy { key(it.vehicleId, it.vehicleServiceTypeId) }

    fun lastService(reminder: VehicleServiceReminder): ServiceTypeLastService? =
        lastService[key(reminder.vehicleId, reminder.vehicleServiceTypeId)]

    fun progress(reminder: VehicleServiceReminder): ReminderProgressData {
        val currentOdometer = maxOf(maxRefuel[reminder.vehicleId] ?: 0L, maxService[reminder.vehicleId] ?: 0L)
        val lastServiceOdometer = lastService(reminder)?.lastOdometer ?: 0L
        val recommendedOdometer = lastServiceOdometer + reminder.every
        val isOverdue = currentOdometer >= recommendedOdometer
        val progress = if (reminder.every > 0) {
            ((currentOdometer - lastServiceOdometer).toFloat() / reminder.every.toFloat()).coerceIn(0f, 1f)
        } else 1f
        return ReminderProgressData(currentOdometer, lastServiceOdometer, recommendedOdometer, isOverdue, progress)
    }

    private fun key(vehicleId: String, serviceTypeId: String) = "$vehicleId|$serviceTypeId"
}

@Composable
internal fun rememberReminderOdometers(
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
): ReminderOdometers = remember(maxRefuelOdometerByVehicle, maxServiceOdometerByVehicle, lastServiceByVehicleAndType) {
    ReminderOdometers(maxRefuelOdometerByVehicle, maxServiceOdometerByVehicle, lastServiceByVehicleAndType)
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
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(Defaults.ContentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
        ) {
            Icon(Icons.Default.Warning, contentDescription = null)
            Text(
                text = stringResource(R.string.reminder_overdue_alert_banner),
                style = MaterialTheme.typography.bodyMedium,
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
    currentOdometer: Long,
    lastServiceOdometer: Long,
    recommendedOdometer: Long,
    progress: Float,
    isOverdue: Boolean,
) {
    val onCardColor = MaterialTheme.colorScheme.onSurface
    val onCardVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val errorAccent = MaterialTheme.colorScheme.error
    val statusText = if (isOverdue) {
        stringResource(R.string.reminder_overdue_by, currentOdometer - recommendedOdometer)
    } else {
        stringResource(R.string.reminder_remaining, recommendedOdometer - currentOdometer)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Defaults.ContentPadding),
            verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall),
        ) {
            // Header: service icon + service type + vehicle
            Row(verticalAlignment = Alignment.CenterVertically) {
                serviceType?.let {
                    Icon(
                        imageVector = iconVectorForKey(it.icon),
                        contentDescription = null,
                        tint = if (isOverdue) errorAccent else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(Defaults.ItemSpacing))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = serviceType?.label ?: vehicleName,
                        style = MaterialTheme.typography.titleMedium,
                        color = onCardColor,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
                    ) {
                        // The vehicle color is user data: it identifies the vehicle.
                        ColorDot(color = rememberVehicleColor(vehicleColor), size = Defaults.ReportColorDotSize)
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
            }

            // Status + interval
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isOverdue) errorAccent else onCardColor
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
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isOverdue) errorAccent else ProgressIndicatorDefaults.linearColor,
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
