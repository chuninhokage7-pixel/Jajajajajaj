package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.InstalledIsoInfo
import com.example.model.IsoFileCategory
import com.example.model.IsoFileEntry
import com.example.model.formatByteSize
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun FilesScreen(
  info: InstalledIsoInfo,
  searchQuery: String,
  selectedCategory: IsoFileCategory,
  onSearchQueryChange: (String) -> Unit,
  onCategoryChange: (IsoFileCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filteredEntries =
    remember(info.entries, searchQuery, selectedCategory) {
      val trimmed = searchQuery.trim().lowercase()
      info.entries.filter { entry ->
        val matchesCategory = selectedCategory == IsoFileCategory.ALL || entry.category == selectedCategory
        val matchesQuery =
          trimmed.isEmpty() ||
            entry.path.lowercase().contains(trimmed) ||
            entry.name.lowercase().contains(trimmed)
        matchesCategory && matchesQuery
      }
    }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 960.dp)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SectionHeader(
        title = "Archivos del ISO",
        subtitle = "${filteredEntries.size} de ${info.totalFiles} archivos · ${info.totalBinFiles} .bin",
      )

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("files_search_input"),
        placeholder = { Text("Buscar ruta o archivo…") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Clear, contentDescription = "Limpiar búsqueda")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = VermilionPrimary,
          unfocusedBorderColor = BronzeBorder,
          focusedContainerColor = LacquerSurface,
          unfocusedContainerColor = LacquerSurface,
          focusedTextColor = ParchmentText,
          unfocusedTextColor = ParchmentText,
        ),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IsoFileCategory.entries.forEach { category ->
          val selected = category == selectedCategory
          FilterChip(
            selected = selected,
            onClick = { onCategoryChange(category) },
            label = { Text(category.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = VermilionContainer,
              selectedLabelColor = ParchmentText,
              containerColor = CharcoalCard,
              labelColor = MutedParchment,
            ),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = BronzeBorder,
              selectedBorderColor = VermilionPrimary,
            ),
          )
        }
      }

      if (filteredEntries.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Sin resultados para este filtro.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedParchment,
          )
        }
      } else {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          shape = MaterialTheme.shapes.large,
          color = CharcoalCard,
          border = BorderStroke(1.dp, BronzeBorder),
        ) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp),
          ) {
            items(items = filteredEntries, key = { "${it.sectorLba}_${it.path}" }) { entry ->
              IsoFileRow(entry = entry)
              HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun IsoFileRow(entry: IsoFileEntry) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = entry.path,
        style = MaterialTheme.typography.labelSmall,
        color = ParchmentText,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "LBA ${entry.sectorLba}" + (entry.crc32Hex?.let { " · CRC $it" } ?: ""),
        style = MaterialTheme.typography.labelSmall,
        color = SubtleStone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Text(
      text = formatByteSize(entry.sizeBytes),
      style = MaterialTheme.typography.labelMedium,
      color = MutedParchment,
    )
  }
}
