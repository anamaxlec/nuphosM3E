package ai.nuphos.android.ui.login

import ai.nuphos.android.ui.components.NuphosActionButton
import ai.nuphos.android.R
import ai.nuphos.android.data.BackendOrigin
import ai.nuphos.android.ui.components.NuphosAlertDialog
import ai.nuphos.android.ui.components.ActionTone
import ai.nuphos.android.ui.components.NuphosDialogButton
import ai.nuphos.android.ui.components.NuphosTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun ServerSettings(origin: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var address by remember { mutableStateOf(origin) }
    var error by remember { mutableStateOf<String?>(null) }
    val saveFailed = stringResource(R.string.shell_server_save_failed)
    fun save(value: String) {
        try { onSave(value); onDismiss() }
        catch (failure: IllegalArgumentException) { error = failure.message }
        catch (_: IllegalStateException) { error = saveFailed }
    }
    NuphosAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shell_server_settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.shell_server_body))
                NuphosTextField(
                    value = address,
                    onValueChange = { address = it; error = null },
                    label = stringResource(R.string.shell_server_address),
                    placeholder = "https://nuphos.example.com",
                    supportingText = error,
                    isError = error != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!BackendOrigin.isCloud(origin)) NuphosActionButton(onClick = { save(BackendOrigin.DEFAULT) }) {
                    Text(stringResource(R.string.shell_use_nuphos_cloud))
                }
            }
        },
        confirmButton = { NuphosDialogButton(tone = ActionTone.Primary, onClick = { save(address) }, enabled = address.isNotBlank()) { Text(stringResource(R.string.shell_save)) } },
        dismissButton = { NuphosDialogButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
