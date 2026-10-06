package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.theme.Defaults

@Composable
fun TankStatusBar(tankStatus: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_tank_status, tankStatus)
    Row(
        // Kept as a hand-drawn 4-segment gauge on purpose: LinearProgressIndicator cannot
        // render quarters. That makes the semantics our job rather than the component's.
        modifier = modifier
            .height(Defaults.GaugeHeight)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(tankStatus / 100f, 0f..1f)
            },
        horizontalArrangement = Arrangement.spacedBy(Defaults.SpacingSmall)
    ) {
        for (i in 0 until 4) {
            val blockStart = i * 25
            val blockEnd = (i + 1) * 25
            val fillFraction = when {
                tankStatus >= blockEnd -> 1f
                tankStatus <= blockStart -> 0f
                else -> (tankStatus - blockStart) / 25f
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall)
                )
                if (fillFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                    )
                }
            }
        }
    }
}
