package com.nctb.learn.feature.curriculum

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.Repo

@Composable
fun ChapterListScreen(
    subjectId: Long,
    classLevel: Int,
    onStartPractice: (Long) -> Unit
) {
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(subjectId, classLevel) {
        try {
            chapters = Repo.chapters(subjectId, classLevel)
        } catch (e: Exception) {
            error = e.message ?: "Could not load chapters"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Chapters", style = MaterialTheme.typography.titleLarge)
            Text(
                "Class $classLevel",
                style = MaterialTheme.typography.bodySmall
            )
        }

        error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        if (chapters.isEmpty() && error == null) {
            item { Text("No chapters for this class yet. An admin can add them.") }
        }

        items(chapters) { chapter ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(chapter.nameBn, style = MaterialTheme.typography.titleSmall)
                        Text(chapter.nameEn, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onStartPractice(chapter.id) }) { Text("Practice") }
                }
            }
        }
    }
}
