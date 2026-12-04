package com.example.offlinestudyplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import kotlinx.coroutines.launch

@Composable
fun TaskFormDialog(
    courseTitle: String,
    existingTask: StudyTaskEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: suspend (title: String, taskType: String, priority: String, durationMinutes: Int) -> String?
) {
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var selectedType by remember { mutableStateOf(existingTask?.taskType ?: "تمرین") }
    var selectedPriority by remember { mutableStateOf(existingTask?.priority ?: "عادی") }
    var durationText by remember { mutableStateOf(existingTask?.durationMinutes?.toString() ?: "45") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val taskTypes = listOf("تمرین", "پروژه", "امتحان")
    val priorities = listOf("کم", "عادی", "زیاد")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (existingTask == null) "افزودن کار به $courseTitle" else "ویرایش کار")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "نوع فعالیت:")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    taskTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type) }
                        )
                    }
                }
                Text(text = "اولویت:")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    priorities.forEach { priority ->
                        FilterChip(
                            selected = selectedPriority == priority,
                            onClick = { selectedPriority = priority },
                            label = { Text(priority) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("عنوان کار") },
                    isError = validationError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() }) {
                            durationText = input
                        }
                    },
                    label = { Text("مدت زمان (دقیقه)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minutes = durationText.toIntOrNull() ?: 0
                    scope.launch {
                        val error = onConfirm(title, selectedType, selectedPriority, minutes)
                        if (error == null) {
                            onDismiss()
                        } else {
                            validationError = error
                        }
                    }
                }
            ) {
                Text(if (existingTask == null) "ثبت" else "ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}