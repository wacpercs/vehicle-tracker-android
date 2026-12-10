package com.autometric.app.ui.detail.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.NoteCategory
import com.autometric.app.ui.components.EmptyStateView
import com.autometric.app.ui.components.ExpandableSectionCard
import com.autometric.app.ui.util.Formatters

@Composable
fun NotesTab(
    notes: List<CarNote>,
    currencySymbol: String,
    onAddNoteClick: () -> Unit,
    onEditNoteClick: (CarNote) -> Unit,
    onTogglePinClick: (CarNote) -> Unit,
    onDeleteNoteClick: (CarNote) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryName?.let { NoteCategory.fromStored(it) }

    val filteredNotes = remember(notes, selectedCategory) {
        if (selectedCategory == null) notes else notes.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_note_btn") {
            Button(
                onClick = onAddNoteClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Добавить заметку")
            }
        }

        item(key = "note_category_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategoryName = null },
                    label = { Text("Все (${notes.size})") }
                )
                NoteCategory.entries.forEach { category ->
                    val count = notes.count { it.category == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategoryName = category.name },
                        label = { Text("${category.displayName} ($count)") }
                    )
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item(key = "notes_empty") {
                EmptyStateView(
                    icon = Icons.Default.NoteAlt,
                    title = "Заметок пока нет",
                    message = "Сохраняйте даты ТО, артикулы запчастей, страховки и важные наблюдения по автомобилю."
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                val metaParts = buildList {
                    add(note.category.displayName)
                    add(Formatters.formatDate(note.createdAtEpochMs))
                    note.odometerKm?.let { add(Formatters.formatKm(it)) }
                    note.cost?.let { add(Formatters.formatCurrency(it, currencySymbol)) }
                }
                ExpandableSectionCard(
                    title = note.title,
                    subtitle = metaParts.joinToString(" • "),
                    initiallyExpanded = note.isPinned,
                    headerLeading = if (note.isPinned) {
                        {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Закреплено",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else null,
                    headerTrailing = {
                        IconButton(onClick = { onTogglePinClick(note) }) {
                            Icon(
                                imageVector = if (note.isPinned) {
                                    Icons.Filled.PushPin
                                } else {
                                    Icons.Outlined.PushPin
                                },
                                contentDescription = "Закрепить"
                            )
                        }
                    }
                ) {
                    if (note.content.isNotBlank()) {
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { onEditNoteClick(note) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Редактировать")
                        }
                        IconButton(onClick = { onDeleteNoteClick(note) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
