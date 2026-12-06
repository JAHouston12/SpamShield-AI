package com.spamshield.mobile.ui.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.ui.components.SectionTitle
import com.spamshield.mobile.ui.components.ShieldIcon
import com.spamshield.mobile.ui.components.ShieldMark
import com.spamshield.mobile.ui.scan.ScanViewModel
import com.spamshield.mobile.ui.theme.SsColors
import kotlinx.coroutines.launch

@Composable
fun AboutScreen(viewModel: ScanViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShieldIcon(color = SsColors.Cyan, size = 56.dp, mark = ShieldMark.Check)
            Column(Modifier.padding(start = 14.dp)) {
                Text("SpamShield Mobile", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("The spam filter that teaches you why.", color = SsColors.Muted, fontSize = 13.sp)
            }
        }

        SectionTitle("How it works")
        StepCard("1", "Share or paste", "Long-press any text, tap Share, then SpamShield. No SMS permission needed, so your inbox stays private.")
        StepCard("2", "See the verdict and the reasons", "Risk meter, red-flag chips, and the exact words that moved the score, not just a 'spam' label.")
        StepCard("3", "Train your instincts", "Play Spot the Scam to learn the tricks scammers use, then compare your gut with the AI.")

        SectionTitle("Under the hood")
        InfoCard(
            "10 machine-learning models (Logistic Regression baseline, Random Forest improved model, XGBoost and more) trained " +
                "on the 5,572-message SMS Spam Collection. The Random Forest reaches about 98.7% accuracy on held-out messages. " +
                "A threat-signal layer adds modern red flags (links, courier and bank impersonation, urgency) that the 2011 data under-represents.",
        )

        SectionTitle("How it's different")
        InfoCard(
            "Truecaller, Hiya, Robokiller, Google Messages and Norton Genie mostly block or label a message without explaining " +
                "it. SpamShield shows its evidence, shares no inbox access, and doubles as a training tool.",
        )

        SectionTitle("Connection")
        ConnectionSettings(viewModel)

        SectionTitle("On the roadmap")
        InfoCard(
            "On-device scoring (export the TF-IDF model to run offline), screenshot scanning with ML Kit OCR, an " +
                "auto-scan notification listener, a Family Guardian alert, and a feedback loop that retrains from 'not spam' reports.",
        )

        Text(
            "TECH 3620 final project. Version 1.0. Detection results are estimates, not guarantees.",
            color = SsColors.Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun StepCard(number: String, title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SsColors.Surface,
        border = BorderStroke(1.dp, SsColors.Outline),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Surface(shape = RoundedCornerShape(50), color = SsColors.Cyan.copy(alpha = 0.18f)) {
                Text(number, color = SsColors.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, color = SsColors.OnSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(body, color = SsColors.Muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun InfoCard(body: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SsColors.Surface,
        border = BorderStroke(1.dp, SsColors.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(body, color = SsColors.OnSurface, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun ConnectionSettings(viewModel: ScanViewModel) {
    val settings = viewModel.settings
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(settings.apiUrl) }
    var offline by remember { mutableStateOf(settings.offlineMode) }
    var status by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SsColors.Surface,
        border = BorderStroke(1.dp, SsColors.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Server URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = SsColors.OnSurface,
                    focusedBorderColor = SsColors.Cyan,
                    unfocusedBorderColor = SsColors.Outline,
                    focusedLabelColor = SsColors.Cyan,
                    unfocusedLabelColor = SsColors.Muted,
                    cursorColor = SsColors.Cyan,
                ),
            )
            Text(
                "Your deployed site (https://...). Emulator to local PC: http://10.0.2.2:8417",
                color = SsColors.Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        settings.apiUrl = url
                        url = settings.apiUrl
                        status = "Saved."
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Cyan, contentColor = SsColors.Background),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Save") }
                OutlinedButton(
                    enabled = !testing,
                    onClick = {
                        settings.apiUrl = url
                        url = settings.apiUrl
                        testing = true
                        status = "Testing..."
                        scope.launch {
                            status = try {
                                "Connected. ${viewModel.repository.ping()} ms round trip."
                            } catch (e: Exception) {
                                "Could not connect: ${e.message ?: e.javaClass.simpleName}"
                            }
                            testing = false
                        }
                    },
                    border = BorderStroke(1.dp, SsColors.Outline),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Test connection", color = SsColors.OnSurface) }
                OutlinedButton(
                    onClick = {
                        settings.resetApiUrl()
                        url = settings.apiUrl
                        status = "Reset to the built-in default."
                    },
                    border = BorderStroke(1.dp, SsColors.Outline),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Reset", color = SsColors.Muted) }
            }
            status?.let { Text(it, color = SsColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }

            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Offline demo mode", color = SsColors.OnSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        "Never use the network. Uses saved demo answers and a lightweight on-device check.",
                        color = SsColors.Muted, fontSize = 12.sp, lineHeight = 17.sp,
                    )
                }
                Switch(
                    checked = offline,
                    onCheckedChange = {
                        offline = it
                        settings.offlineMode = it
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = SsColors.Cyan, checkedThumbColor = SsColors.Background),
                )
            }
        }
    }
}
