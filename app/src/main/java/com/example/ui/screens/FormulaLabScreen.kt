package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.FormulaEntity
import com.example.data.local.NetTopic
import com.example.domain.DelayResult
import com.example.domain.SubnetResult
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.tr
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FormulaLabScreen(
    subnetIp: String,
    subnetPrefix: Int,
    subnetResult: SubnetResult,
    packetBytes: String,
    bandwidthMbps: String,
    distanceKm: String,
    delayResult: DelayResult,
    formulas: List<FormulaEntity>,
    formulaTopic: String,
    formulaQuery: String,
    onIpChange: (String) -> Unit,
    onPrefixChange: (Int) -> Unit,
    onDelayInputChange: (String?, String?, String?) -> Unit,
    onFormulaTopicChange: (String) -> Unit,
    onFormulaQueryChange: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(tr("ক্যালকুলেটর ল্যাব", "Calculator Lab")) },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = tr("সাবনেটিং ও ডিলে ক্যালকুলেটর", "Subnetting & Delay Calculator")
                        )
                    },
                    modifier = Modifier.testTag("tab_subnet_calculator")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(tr("ফর্মুলা ও CLI", "Formulas & CLI")) },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Functions,
                            contentDescription = tr("ফর্মুলা শিট", "Formula Sheet")
                        )
                    },
                    modifier = Modifier.testTag("tab_formula_sheet")
                )
            }

            if (selectedTab == 0) {
                CalculatorLabContent(
                    subnetIp = subnetIp,
                    subnetPrefix = subnetPrefix,
                    subnetResult = subnetResult,
                    packetBytes = packetBytes,
                    bandwidthMbps = bandwidthMbps,
                    distanceKm = distanceKm,
                    delayResult = delayResult,
                    onIpChange = onIpChange,
                    onPrefixChange = onPrefixChange,
                    onDelayInputChange = onDelayInputChange
                )
            } else {
                FormulaSheetContent(
                    formulas = formulas,
                    formulaTopic = formulaTopic,
                    formulaQuery = formulaQuery,
                    onTopicChange = onFormulaTopicChange,
                    onQueryChange = onFormulaQueryChange
                )
            }
        }
    }
}

@Composable
private fun CalculatorLabContent(
    subnetIp: String,
    subnetPrefix: Int,
    subnetResult: SubnetResult,
    packetBytes: String,
    bandwidthMbps: String,
    distanceKm: String,
    delayResult: DelayResult,
    onIpChange: (String) -> Unit,
    onPrefixChange: (Int) -> Unit,
    onDelayInputChange: (String?, String?, String?) -> Unit
) {
    val lang = LocalAppLanguage.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("IPv4 Subnetting ও CIDR ক্যালকুলেটর", "IPv4 Subnetting & CIDR Calculator"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = subnetIp,
                        onValueChange = onIpChange,
                        singleLine = true,
                        label = { Text(tr("IPv4 অ্যাড্রেস (যেমন: 192.168.10.25)", "IPv4 Address (e.g., 192.168.10.25)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subnet_ip_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("CIDR প্রিফিক্স: /$subnetPrefix", "CIDR Prefix: /$subnetPrefix"),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoCodeFamily),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mask: ${subnetResult.subnetMask.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoCodeFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Slider(
                        value = subnetPrefix.toFloat(),
                        onValueChange = { onPrefixChange(it.roundToInt()) },
                        valueRange = 8f..32f,
                        steps = 23,
                        modifier = Modifier.testTag("subnet_prefix_slider")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(16, 24, 25, 26, 27, 28, 29, 30).forEach { preset ->
                            FilterChip(
                                selected = subnetPrefix == preset,
                                onClick = { onPrefixChange(preset) },
                                label = { Text("/$preset") }
                            )
                        }
                    }

                    if (!subnetResult.isValid) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = subnetResult.errorMessage(lang) ?: tr("সঠিক IP লিখুন", "Enter a valid IP"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ResultKeyValueRow("Network Address", subnetResult.networkAddress)
                            ResultKeyValueRow("Broadcast Address", subnetResult.broadcastAddress)
                            ResultKeyValueRow(
                                "Usable Host Range",
                                "${subnetResult.firstUsableHost} - ${subnetResult.lastUsableHost}"
                            )
                            ResultKeyValueRow("Usable / Total IPs", "${subnetResult.usableHosts} / ${subnetResult.totalAddresses}")
                            ResultKeyValueRow("Wildcard Mask", subnetResult.wildcardMask)
                            ResultKeyValueRow(
                                tr("Class ও ধরন", "Class & Scope"),
                                "${subnetResult.ipClass} • ${subnetResult.scopeLabelBn}"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "IP Bin:   ${subnetResult.binaryIp}\nMask Bin: ${subnetResult.binaryMask}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoCodeFamily)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Delay & Bandwidth-Delay Product Calculator
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr(
                            "Transmission, Propagation Delay ও BDP ক্যালকুলেটর",
                            "Transmission, Propagation Delay & BDP Calculator"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = packetBytes,
                            onValueChange = { onDelayInputChange(it, null, null) },
                            label = { Text("Packet (Bytes)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bandwidthMbps,
                            onValueChange = { onDelayInputChange(null, it, null) },
                            label = { Text("BW (Mbps)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = distanceKm,
                            onValueChange = { onDelayInputChange(null, null, it) },
                            label = { Text(tr("দূরত্ব (km)", "Distance (km)")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ResultKeyValueRow(
                        "Transmission Delay (L/R)",
                        String.format(Locale.US, "%.4f ms", delayResult.transmissionMs)
                    )
                    ResultKeyValueRow(
                        "Propagation Delay (d/s)",
                        String.format(Locale.US, "%.4f ms", delayResult.propagationMs)
                    )
                    ResultKeyValueRow(
                        "One-way Total Delay",
                        String.format(Locale.US, "%.4f ms", delayResult.totalMs)
                    )
                    ResultKeyValueRow(
                        "Bandwidth-Delay Product (BDP)",
                        String.format(Locale.US, "%.1f Bytes (%.2f KB)", delayResult.bdpBytes, delayResult.bdpBytes / 1024.0)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultKeyValueRow(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.46f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MonoCodeFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.54f)
            )
        }
    }
}

@Composable
private fun FormulaSheetContent(
    formulas: List<FormulaEntity>,
    formulaTopic: String,
    formulaQuery: String,
    onTopicChange: (String) -> Unit,
    onQueryChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = formulaQuery,
                onValueChange = onQueryChange,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = tr("ফর্মুলা সার্চ", "Search formulas")) },
                placeholder = { Text(tr("ফর্মুলা বা CLI কমান্ড খুঁজুন...", "Search formulas or CLI commands...")) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = formulaTopic == "ALL",
                    onClick = { onTopicChange("ALL") },
                    label = { Text(tr("সব ফর্মুলা", "All Formulas")) }
                )
                NetTopic.entries.forEach { topic ->
                    FilterChip(
                        selected = formulaTopic == topic.key,
                        onClick = { onTopicChange(topic.key) },
                        label = { Text(topic.shortEn) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(formulas, key = { it.id }) { formula ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formula.titleBn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = formula.formulaEn,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = MonoCodeFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (formula.exampleEn.isNotBlank()) {
                            Text(
                                text = tr("উদাহরণ: ${formula.exampleEn}", "Example: ${formula.exampleEn}"),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = formula.explanationBn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
