package com.ignitgroup.todoapp.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme

/**
 * Outlined text field with the app's shape and colors. A non-null [errorText] puts the
 * field into the error state and shows the message below it.
 */
@Composable
fun TodoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    imeAction: ImeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        isError = errorText != null,
        supportingText = errorText?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = TodoTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction,
        ),
        keyboardActions = keyboardActions,
        shape = TodoTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TodoTheme.extendedColors.card,
            unfocusedContainerColor = TodoTheme.extendedColors.card,
            errorContainerColor = TodoTheme.extendedColors.card,
            unfocusedBorderColor = TodoTheme.colors.outline,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun TodoTextFieldPreview() {
    TodoTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TodoTextField(value = "Buy groceries", onValueChange = {}, label = "Title", modifier = Modifier.fillMaxWidth())
            TodoTextField(value = "", onValueChange = {}, label = "Title", errorText = "Title is required", modifier = Modifier.fillMaxWidth())
        }
    }
}
