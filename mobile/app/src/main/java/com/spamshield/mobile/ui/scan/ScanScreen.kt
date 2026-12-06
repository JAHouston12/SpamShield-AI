package com.spamshield.mobile.ui.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.spamshield.mobile.ui.components.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.data.DemoMessages
import com.spamshield.mobile.ui.components.ShieldIcon
import com.spamshield.mobile.ui.components.ShieldMark
import com.spamshield.mobile.ui.theme.SsColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ScanScreen(viewModel: ScanViewModel, onOpenJury: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val scroll = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // A harmless focus target (the header). On older Android versions FocusManager.clearFocus() hands focus
    // straight back to the text field, which pops the keyboard open again, so we move focus here instead.
    val focusSink = remember { FocusRequester() }
    fun dismissKeyboard() {
        focusSink.requestFocus()
        keyboard?.hide()
    }
    LaunchedEffect(Unit) { focusSink.requestFocus() }

    // Bring the verdict area to the top of the screen when a scan starts and again when its result arrives.
    var resultTop by remember { mutableStateOf(0) }
    LaunchedEffect(state.loading, state.result, state.error) {
        if (state.loading || state.result != null || state.error != null) {
            delay(80) // let the new content be laid out so resultTop is current
            scroll.animateScrollTo((resultTop - 24).coerceAtLeast(0))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Header(Modifier.focusRequester(focusSink).focusable())

        OutlinedTextField(
            value = state.input,
            onValueChange = viewModel::onInputChange,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 130.dp),
            maxLines = 8,
            label = { Text("Suspicious message") },
            placeholder = { Text("Paste a text, email or DM here. Or share one to SpamShield from any app.") },
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            colors = TextFieldDefaults.outlinedTextFieldColors(
                focusedBorderColor = SsColors.Cyan,
                unfocusedBorderColor = SsColors.Outline,
                focusedLabelColor = SsColors.Cyan,
                unfocusedLabelColor = SsColors.Muted,
                backgroundColor = SsColors.Surface,
                textColor = SsColors.OnSurface,
                cursorColor = SsColors.Cyan,
            ),
        )

        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    dismissKeyboard()
                    viewModel.scan()
                },
                enabled = !state.loading,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Cyan, contentColor = SsColors.Background),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Scan message", fontWeight = FontWeight.SemiBold) }

            OutlinedButton(
                onClick = {
                    clipboard.getText()?.text?.let {
                        viewModel.onInputChange(it)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SsColors.Outline),
            ) { Text("Paste", color = SsColors.OnSurface) }

            OutlinedButton(
                onClick = viewModel::clear,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SsColors.Outline),
            ) { Text("Clear", color = SsColors.Muted) }
        }

        Text(
            "TRY AN EXAMPLE",
            color = SsColors.Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoMessages.all.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SsColors.SurfaceHigh,
                    border = BorderStroke(1.dp, SsColors.Outline),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        viewModel.onInputChange(sample.text)
                        dismissKeyboard()
                        viewModel.scan()
                    },
                ) {
                    Text(
                        sample.title,
                        color = SsColors.OnSurface,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
                .onGloballyPositioned { resultTop = it.positionInParent().y.toInt() },
        ) {
            when {
                state.loading -> LoadingPanel()
                state.error != null -> ErrorPanel(state.error!!)
                state.result != null -> VerdictCard(result = state.result!!, onConveneJury = onOpenJury)
                else -> EmptyPanel()
            }
        }
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        ShieldIcon(color = SsColors.Cyan, size = 44.dp, mark = ShieldMark.Check)
        Column(Modifier.padding(start = 12.dp)) {
            Text("SpamShield", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("The spam filter that teaches you why.", color = SsColors.Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun LoadingPanel() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = SsColors.Cyan, modifier = Modifier.size(36.dp))
        Text("Analyzing with 10 machine-learning models...", color = SsColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun ErrorPanel(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SsColors.Critical.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, SsColors.Critical.copy(alpha = 0.5f)),
    ) {
        Text(message, color = SsColors.OnSurface, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun EmptyPanel() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShieldIcon(color = SsColors.Outline, size = 64.dp, mark = ShieldMark.None)
        Text(
            "Share any suspicious text to SpamShield, or paste one above.\nYou'll see a verdict and the reasons behind it.",
            color = SsColors.Muted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
