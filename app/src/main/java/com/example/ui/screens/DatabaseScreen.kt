package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArmorSkillEntry
import com.example.data.ComboRecipeEntry
import com.example.data.DatabaseCategory
import com.example.data.KeyQuestEntry
import com.example.data.Mhp3rdDatabase
import com.example.data.MonsterEntry
import com.example.data.WeaponTypeEntry
import com.example.ui.components.LacquerCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.ExtraStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun DatabaseScreen(
  selectedCategory: DatabaseCategory,
  searchQuery: String,
  favorites: Set<String>,
  favoritesOnly: Boolean,
  onCategoryChange: (DatabaseCategory) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = LocalExtraStrings.current
  val query = searchQuery.trim().lowercase()

  val filteredMonsters =
    remember(query, favorites, favoritesOnly) {
      Mhp3rdDatabase.monsters.filter { m ->
        val favOk = !favoritesOnly || m.id in favorites
        val qOk = query.isEmpty() ||
          m.name.lowercase().contains(query) ||
          m.species.lowercase().contains(query) ||
          m.habitats.lowercase().contains(query) ||
          m.weaknesses.any { it.lowercase().contains(query) } ||
          m.materials.any { it.lowercase().contains(query) }
        favOk && qOk
      }
    }

  val filteredQuests =
    remember(query, favorites, favoritesOnly) {
      Mhp3rdDatabase.keyQuests.filter { q ->
        val favOk = !favoritesOnly || q.id in favorites
        val qOk = query.isEmpty() ||
          q.title.lowercase().contains(query) ||
          q.rank.lowercase().contains(query) ||
          q.target.lowercase().contains(query) ||
          q.location.lowercase().contains(query)
        favOk && qOk
      }
    }

  val filteredWeapons =
    remember(query, favorites, favoritesOnly) {
      Mhp3rdDatabase.weaponTypes.filter { w ->
        val favOk = !favoritesOnly || w.id in favorites
        val qOk = query.isEmpty() ||
          w.name.lowercase().contains(query) ||
          w.damageType.lowercase().contains(query) ||
          w.tip.lowercase().contains(query)
        favOk && qOk
      }
    }

  val filteredSkills =
    remember(query, favorites, favoritesOnly) {
      Mhp3rdDatabase.armorSkills.filter { s ->
        val favOk = !favoritesOnly || s.id in favorites
        val qOk = query.isEmpty() ||
          s.name.lowercase().contains(query) ||
          s.effect.lowercase().contains(query) ||
          s.decorations.lowercase().contains(query)
        favOk && qOk
      }
    }

  val filteredCombos =
    remember(query, favorites, favoritesOnly) {
      Mhp3rdDatabase.comboRecipes.filter { c ->
        val favOk = !favoritesOnly || c.id in favorites
        val qOk = query.isEmpty() ||
          c.result.lowercase().contains(query) ||
          c.ingredientA.lowercase().contains(query) ||
          c.ingredientB.lowercase().contains(query) ||
          c.category.lowercase().contains(query)
        favOk && qOk
      }
    }

  var selectedId by remember { mutableStateOf("") }

  LaunchedEffect(selectedCategory, searchQuery, favoritesOnly) {
    selectedId =
      when (selectedCategory) {
        DatabaseCategory.MONSTERS -> filteredMonsters.firstOrNull()?.id.orEmpty()
        DatabaseCategory.QUESTS -> filteredQuests.firstOrNull()?.id.orEmpty()
        DatabaseCategory.WEAPONS -> filteredWeapons.firstOrNull()?.id.orEmpty()
        DatabaseCategory.SKILLS -> filteredSkills.firstOrNull()?.id.orEmpty()
        DatabaseCategory.ITEMS -> filteredCombos.firstOrNull()?.id.orEmpty()
      }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Search + Favorites toggle + Category filter pills
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(extra.dbSearchPlaceholder, color = SubtleStone) },
        singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedParchment, modifier = Modifier.size(18.dp)) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Clear, contentDescription = extra.clearSearch, tint = MutedParchment, modifier = Modifier.size(18.dp))
            }
          }
        },
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = VermilionPrimary,
          unfocusedBorderColor = BronzeBorder,
          focusedTextColor = ParchmentText,
          unfocusedTextColor = ParchmentText,
          focusedContainerColor = CharcoalCard,
          unfocusedContainerColor = CharcoalCard,
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.weight(1f).testTag("database_search_input"),
      )

      // Favorites filter toggle chip
      Box(
        modifier = Modifier
          .height(48.dp)
          .clickable(onClick = onToggleFavoritesOnly)
          .testTag("database_favorites_filter"),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(9.dp),
          color = if (favoritesOnly) AmberContainer else CharcoalCardHigh,
          border = BorderStroke(
            width = if (favoritesOnly) 1.25.dp else 1.dp,
            color = if (favoritesOnly) AmberWarning else MutedParchment.copy(alpha = 0.45f),
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = extra.dbFavoritesOnly,
              tint = if (favoritesOnly) AmberWarning else ParchmentText,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = extra.dbFavoritesOnly,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
              color = if (favoritesOnly) AmberWarning else ParchmentText,
              maxLines = 1,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      DatabaseCategory.entries.forEach { category ->
        val selected = category == selectedCategory
        val label =
          when (category) {
            DatabaseCategory.MONSTERS -> extra.dbCatMonsters
            DatabaseCategory.QUESTS -> extra.dbCatQuests
            DatabaseCategory.WEAPONS -> extra.dbCatWeapons
            DatabaseCategory.SKILLS -> extra.dbCatSkills
            DatabaseCategory.ITEMS -> extra.dbCatItems
          }
        Box(
          modifier = Modifier.height(44.dp).clickable { onCategoryChange(category) },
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
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
              color = if (selected) Color.White else ParchmentText,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }
    }

    // Two-pane landscape List-Detail explorer
    Row(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      LazyColumn(
        modifier = Modifier.weight(0.45f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        when (selectedCategory) {
          DatabaseCategory.MONSTERS -> items(filteredMonsters, key = { it.id }) { m ->
            DatabaseListRow(
              title = m.name,
              subtitle = "${m.species} · ${m.weaknesses.first()}",
              selected = m.id == selectedId,
              isFavorite = m.id in favorites,
              onToggleFavorite = { onToggleFavorite(m.id) },
              onClick = { selectedId = m.id },
            )
          }
          DatabaseCategory.QUESTS -> items(filteredQuests, key = { it.id }) { q ->
            DatabaseListRow(
              title = q.title,
              subtitle = "${q.rank}${if (q.isUrgent) " · ${extra.dbUrgentBadge}" else ""} · ${q.location}",
              selected = q.id == selectedId,
              isFavorite = q.id in favorites,
              onToggleFavorite = { onToggleFavorite(q.id) },
              onClick = { selectedId = q.id },
            )
          }
          DatabaseCategory.WEAPONS -> items(filteredWeapons, key = { it.id }) { w ->
            DatabaseListRow(
              title = w.name,
              subtitle = "${w.damageType} · ${w.mobility}",
              selected = w.id == selectedId,
              isFavorite = w.id in favorites,
              onToggleFavorite = { onToggleFavorite(w.id) },
              onClick = { selectedId = w.id },
            )
          }
          DatabaseCategory.SKILLS -> items(filteredSkills, key = { it.id }) { s ->
            DatabaseListRow(
              title = s.name,
              subtitle = "${s.points} · ${s.effect}",
              selected = s.id == selectedId,
              isFavorite = s.id in favorites,
              onToggleFavorite = { onToggleFavorite(s.id) },
              onClick = { selectedId = s.id },
            )
          }
          DatabaseCategory.ITEMS -> items(filteredCombos, key = { it.id }) { c ->
            DatabaseListRow(
              title = c.result,
              subtitle = "${c.ingredientA} + ${c.ingredientB}",
              selected = c.id == selectedId,
              isFavorite = c.id in favorites,
              onToggleFavorite = { onToggleFavorite(c.id) },
              onClick = { selectedId = c.id },
            )
          }
        }
      }

      LacquerCard(modifier = Modifier.weight(0.55f).fillMaxHeight()) {
        Column(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (selectedCategory) {
            DatabaseCategory.MONSTERS -> {
              val m = filteredMonsters.firstOrNull { it.id == selectedId } ?: filteredMonsters.firstOrNull()
              if (m != null) MonsterDetailContent(m, m.id in favorites, { onToggleFavorite(m.id) }, extra)
              else EmptyDetailState(extra.noResults)
            }
            DatabaseCategory.QUESTS -> {
              val q = filteredQuests.firstOrNull { it.id == selectedId } ?: filteredQuests.firstOrNull()
              if (q != null) QuestDetailContent(q, q.id in favorites, { onToggleFavorite(q.id) }, extra)
              else EmptyDetailState(extra.noResults)
            }
            DatabaseCategory.WEAPONS -> {
              val w = filteredWeapons.firstOrNull { it.id == selectedId } ?: filteredWeapons.firstOrNull()
              if (w != null) WeaponDetailContent(w, w.id in favorites, { onToggleFavorite(w.id) }, extra)
              else EmptyDetailState(extra.noResults)
            }
            DatabaseCategory.SKILLS -> {
              val s = filteredSkills.firstOrNull { it.id == selectedId } ?: filteredSkills.firstOrNull()
              if (s != null) SkillDetailContent(s, s.id in favorites, { onToggleFavorite(s.id) }, extra)
              else EmptyDetailState(extra.noResults)
            }
            DatabaseCategory.ITEMS -> {
              val c = filteredCombos.firstOrNull { it.id == selectedId } ?: filteredCombos.firstOrNull()
              if (c != null) ComboDetailContent(c, c.id in favorites, { onToggleFavorite(c.id) }, extra)
              else EmptyDetailState(extra.noResults)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DatabaseListRow(
  title: String,
  subtitle: String,
  selected: Boolean,
  isFavorite: Boolean,
  onToggleFavorite: () -> Unit,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(10.dp),
    color = if (selected) VermilionContainer.copy(alpha = 0.55f) else CharcoalCard,
    border = BorderStroke(1.dp, if (selected) VermilionPrimary.copy(alpha = 0.9f) else BronzeBorder),
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = ParchmentText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) ParchmentText.copy(alpha = 0.8f) else MutedParchment,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onToggleFavorite) {
        Icon(
          imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
          contentDescription = null,
          tint = if (isFavorite) AmberWarning else SubtleStone,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonsterDetailContent(
  monster: MonsterEntry,
  isFavorite: Boolean,
  onToggleFavorite: () -> Unit,
  extra: ExtraStrings,
) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Column(modifier = Modifier.weight(1f)) {
      Text(monster.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ParchmentText)
      Text(monster.species, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
    }
    FavoriteStarButton(isFavorite, onToggleFavorite, extra)
    StatusPill(text = monster.element, dotColor = VermilionPrimary, backgroundColor = VermilionContainer, contentColor = ParchmentText)
  }
  HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
  Text(extra.dbWeaknesses, style = MaterialTheme.typography.labelMedium, color = SubtleStone)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    monster.weaknesses.forEachIndexed { idx, elem ->
      StatusPill(
        text = "${idx + 1}. $elem",
        dotColor = if (idx == 0) VermilionPrimary else MutedParchment,
        backgroundColor = if (idx == 0) VermilionContainer else ObsidianBg,
        contentColor = ParchmentText,
      )
    }
  }
  if (monster.materials.isNotEmpty()) {
    Text(extra.dbMaterials, style = MaterialTheme.typography.labelMedium, color = SubtleStone)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      monster.materials.forEach { mat ->
        Surface(
          shape = RoundedCornerShape(7.dp),
          color = ObsidianBg,
          border = BorderStroke(1.dp, BronzeBorder),
        ) {
          Text(mat, style = MaterialTheme.typography.labelSmall, color = ParchmentText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }
      }
    }
  }
  DetailField(extra.dbWeakSpots, monster.weakSpots)
  DetailField(extra.dbBreakableParts, monster.breakableParts)
  DetailField(extra.dbHabitats, monster.habitats)
  DetailField(extra.dbHuntTip, monster.notes)
}

@Composable
private fun QuestDetailContent(quest: KeyQuestEntry, isFavorite: Boolean, onToggleFavorite: () -> Unit, extra: ExtraStrings) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Column(modifier = Modifier.weight(1f)) {
      Text(quest.title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ParchmentText)
      Text(quest.rank, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
    }
    FavoriteStarButton(isFavorite, onToggleFavorite, extra)
    StatusPill(
      text = if (quest.isUrgent) extra.dbUrgentBadge else extra.dbKeyBadge,
      dotColor = if (quest.isUrgent) AmberWarning else VermilionPrimary,
      backgroundColor = if (quest.isUrgent) AmberContainer else VermilionContainer,
      contentColor = if (quest.isUrgent) AmberWarning else ParchmentText,
    )
  }
  HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
  DetailField(extra.dbTargetLabel, quest.target)
  DetailField(extra.dbMapLabel, quest.location)
}

@Composable
private fun WeaponDetailContent(weapon: WeaponTypeEntry, isFavorite: Boolean, onToggleFavorite: () -> Unit, extra: ExtraStrings) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(weapon.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ParchmentText, modifier = Modifier.weight(1f))
    FavoriteStarButton(isFavorite, onToggleFavorite, extra)
  }
  HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
  DetailField(extra.dbDamageType, weapon.damageType)
  DetailField(extra.dbMobility, weapon.mobility)
  DetailField(extra.dbUsageTip, weapon.tip)
}

@Composable
private fun SkillDetailContent(skill: ArmorSkillEntry, isFavorite: Boolean, onToggleFavorite: () -> Unit, extra: ExtraStrings) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(skill.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ParchmentText, modifier = Modifier.weight(1f))
    FavoriteStarButton(isFavorite, onToggleFavorite, extra)
    StatusPill(text = skill.points, dotColor = VermilionPrimary, backgroundColor = VermilionContainer, contentColor = ParchmentText)
  }
  HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
  DetailField(extra.dbEffectLabel, skill.effect)
  DetailField(extra.dbDecorationsLabel, skill.decorations)
}

@Composable
private fun ComboDetailContent(combo: ComboRecipeEntry, isFavorite: Boolean, onToggleFavorite: () -> Unit, extra: ExtraStrings) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(combo.result, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ParchmentText, modifier = Modifier.weight(1f))
    FavoriteStarButton(isFavorite, onToggleFavorite, extra)
    StatusPill(text = combo.category, dotColor = VermilionPrimary, backgroundColor = VermilionContainer, contentColor = ParchmentText)
  }
  HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
  DetailField(extra.dbRecipeLabel, "${combo.ingredientA}  +  ${combo.ingredientB}")
  DetailField(extra.dbEffectLabel, combo.effect)
}

@Composable
private fun FavoriteStarButton(isFavorite: Boolean, onClick: () -> Unit, extra: ExtraStrings) {
  IconButton(onClick = onClick) {
    Icon(
      imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
      contentDescription = if (isFavorite) extra.dbFavoriteRemove else extra.dbFavoriteAdd,
      tint = if (isFavorite) AmberWarning else MutedParchment,
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
private fun DetailField(label: String, value: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = SubtleStone)
    Text(value, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
  }
}

@Composable
private fun EmptyDetailState(text: String) {
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
  }
}
