package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DataFolderSummary
import com.example.data.SaveSlotInfo
import com.example.model.InstalledIsoInfo
import com.example.model.IsoFileCategory
import com.example.model.IsoFileEntry
import com.example.model.formatByteSize
import com.example.ui.StorageSubTab
import com.example.ui.components.LacquerCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilesScreen(
  info: InstalledIsoInfo?,
  searchQuery: String,
  selectedCategory: IsoFileCategory,
  activeSubTab: StorageSubTab,
  dataFolderName: String?,
  dataFolderSummary: DataFolderSummary?,
  isDataFolderBusy: Boolean,
  onSelectSubTab: (StorageSubTab) -> Unit,
  onSelectDataFolderClick: () -> Unit,
  onRefreshSavesClick: () -> Unit,
  onBackupZipClick: () -> Unit,
  onRestoreZipClick: () -> Unit,
  onSelectIsoClick: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onCategoryChange: (IsoFileCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = LocalExtraStrings.current
  val appStrings = LocalAppStrings.current

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 980.dp)
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Compact sub-tab switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SubTabChip(
          label = extra.storageTabSaves,
          selected = activeSubTab == StorageSubTab.SAVES,
          onClick = { onSelectSubTab(StorageSubTab.SAVES) },
          modifier = Modifier.testTag("storage_tab_saves"),
        )
        SubTabChip(
          label = extra.storageTabIso,
          selected = activeSubTab == StorageSubTab.ISO_FILES,
          onClick = { onSelectSubTab(StorageSubTab.ISO_FILES) },
          modifier = Modifier.testTag("storage_tab_iso"),
        )
        Spacer(Modifier.weight(1f))
        if (activeSubTab == StorageSubTab.SAVES && dataFolderSummary != null) {
          StatusPill(
            text = extra.savesSummary(dataFolderSummary.saves.size, formatByteSize(dataFolderSummary.totalSavedataBytes)),
            dotColor = VermilionPrimary,
            backgroundColor = VermilionContainer,
            contentColor = ParchmentText,
          )
        }
      }

      if (activeSubTab == StorageSubTab.SAVES) {
        SavedataSection(
          dataFolderName = dataFolderName,
          summary = dataFolderSummary,
          isBusy = isDataFolderBusy,
          localeTag = appStrings.language.localeTag,
          onSelectFolderClick = onSelectDataFolderClick,
          onRefreshClick = onRefreshSavesClick,
          onBackupZipClick = onBackupZipClick,
          onRestoreZipClick = onRestoreZipClick,
          modifier = Modifier.weight(1f),
        )
      } else {
        if (info == null) {
          Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            LacquerCard(modifier = Modifier.widthIn(max = 420.dp)) {
              Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(appStrings.emptyIsoTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                Text(
                  appStrings.emptyIsoBody,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MutedParchment,
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = onSelectIsoClick,
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = VermilionPrimary, contentColor = Color.White),
                  modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                  Text(appStrings.selectIso)
                }
              }
            }
          }
        } else {
          IsoExplorerSection(
            info = info,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
            onSearchQueryChange = onSearchQueryChange,
            onCategoryChange = onCategoryChange,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun SavedataSection(
  dataFolderName: String?,
  summary: DataFolderSummary?,
  isBusy: Boolean,
  localeTag: String,
  onSelectFolderClick: () -> Unit,
  onRefreshClick: () -> Unit,
  onBackupZipClick: () -> Unit,
  onRestoreZipClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = LocalExtraStrings.current

  if (dataFolderName == null) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      LacquerCard(modifier = Modifier.widthIn(max = 460.dp)) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(32.dp))
          Text(extra.noDataFolderTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
          Text(
            extra.noDataFolderBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedParchment,
            textAlign = TextAlign.Center,
          )
          Button(
            onClick = onSelectFolderClick,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VermilionPrimary, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("savedata_select_folder_button"),
          ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(extra.selectFolder)
          }
        }
      }
    }
    return
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Action bar: backup ZIP, restore ZIP, change folder, refresh
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = onBackupZipClick,
        enabled = !isBusy,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VermilionPrimary, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.height(48.dp).testTag("backup_savedata_zip_button"),
      ) {
        Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(extra.backupZip, maxLines = 1)
      }

      OutlinedButton(
        onClick = onRestoreZipClick,
        enabled = !isBusy,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MutedParchment.copy(alpha = 0.5f)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.height(48.dp).testTag("restore_savedata_zip_button"),
      ) {
        Icon(Icons.Filled.Restore, contentDescription = null, tint = ParchmentText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(extra.restoreZip, color = ParchmentText, maxLines = 1)
      }

      OutlinedButton(
        onClick = onSelectFolderClick,
        enabled = !isBusy,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BronzeBorder),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.height(48.dp),
      ) {
        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = MutedParchment, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(dataFolderName, color = ParchmentText, maxLines = 1)
      }

      IconButton(
        onClick = onRefreshClick,
        enabled = !isBusy,
        modifier = Modifier.testTag("refresh_savedata_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VermilionPrimary)
        } else {
          Icon(Icons.Filled.Refresh, contentDescription = extra.refreshLabel, tint = ParchmentText)
        }
      }
    }

    val saves = summary?.saves.orEmpty()
    if (saves.isEmpty() && !isBusy) {
      Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
        Text(extra.noSavesFound, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth().weight(1f),
        shape = MaterialTheme.shapes.large,
        color = CharcoalCard,
        border = BorderStroke(1.dp, BronzeBorder),
      ) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
          items(items = saves, key = { it.documentId }) { slot ->
            SaveSlotRow(slot = slot, localeTag = localeTag, filesLabel = extra.filesCountLabel(slot.fileCount))
            HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}

@Composable
private fun SaveSlotRow(slot: SaveSlotInfo, localeTag: String, filesLabel: String) {
  val dateText =
    remember(slot.lastModifiedMillis, localeTag) {
      if (slot.lastModifiedMillis > 0L) {
        SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag(localeTag)).format(Date(slot.lastModifiedMillis))
      } else {
        "—"
      }
    }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(VermilionContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Filled.Save, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(20.dp))
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = slot.displayTitle,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = ParchmentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${slot.folderName} · $filesLabel · $dateText",
        style = MaterialTheme.typography.labelSmall,
        color = SubtleStone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Text(
      text = formatByteSize(slot.totalSizeBytes),
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
      color = MutedParchment,
    )
  }
}

@Composable
private fun IsoExplorerSection(
  info: InstalledIsoInfo,
  searchQuery: String,
  selectedCategory: IsoFileCategory,
  onSearchQueryChange: (String) -> Unit,
  onCategoryChange: (IsoFileCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = LocalExtraStrings.current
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

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier.weight(1f).testTag("files_search_input"),
        placeholder = { Text(extra.searchIsoPlaceholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Clear, contentDescription = extra.clearSearch)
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

      Text(
        text = extra.isoFilesSubtitle(filteredEntries.size, info.totalFiles, info.totalBinFiles),
        style = MaterialTheme.typography.labelSmall,
        color = SubtleStone,
        maxLines = 1,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
      Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
        Text(extra.noResults, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth().weight(1f),
        shape = MaterialTheme.shapes.large,
        color = CharcoalCard,
        border = BorderStroke(1.dp, BronzeBorder),
      ) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
          items(items = filteredEntries, key = { "${it.sectorLba}_${it.path}" }) { entry ->
            IsoFileRow(entry = entry)
            HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}

@Composable
private fun SubTabChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(9.dp),
      color = if (selected) VermilionContainer else CharcoalCardHigh,
      border = BorderStroke(
        width = if (selected) 1.25.dp else 1.dp,
        color = if (selected) Color.White else MutedParchment.copy(alpha = 0.45f),
      ),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = if (selected) Color.White else ParchmentText,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
      )
    }
  }
}

@Composable
private fun IsoFileRow(entry: IsoFileEntry) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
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
