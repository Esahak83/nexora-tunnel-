package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TunnelCategory
import com.example.data.TunnelConfig
import com.example.data.TunnelSettings
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.ProtocolChip
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigsScreen(
  configs: List<TunnelConfig>,
  settings: TunnelSettings,
  searchQuery: String,
  selectedCategory: TunnelCategory,
  sortByLatency: Boolean,
  isVipApproved: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onSelectCategory: (TunnelCategory) -> Unit,
  onAddConfigClick: () -> Unit,
  onReloadClick: () -> Unit,
  onToggleSort: () -> Unit,
  onSelectConfig: (TunnelConfig) -> Unit,
  onOpenConfigActions: (TunnelConfig) -> Unit,
  onImportFromFileClick: () -> Unit,
  onExportConfigsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  var showFileSheet by remember { mutableStateOf(false) }

  val hasMyConfigs = remember(configs) {
    configs.any { it.category == TunnelCategory.MY_CONFIGS.name }
  }
  val effectiveCategory = if (selectedCategory == TunnelCategory.MY_CONFIGS && !hasMyConfigs) {
    TunnelCategory.TUNNELS
  } else {
    selectedCategory
  }

  LaunchedEffect(hasMyConfigs, selectedCategory) {
    if (!hasMyConfigs && selectedCategory == TunnelCategory.MY_CONFIGS) {
      onSelectCategory(TunnelCategory.TUNNELS)
    }
  }

  val filtered = remember(configs, searchQuery, effectiveCategory, sortByLatency, settings.autoHideExpired) {
    configs
      .filter { it.category == effectiveCategory.name }
      .filter { !settings.autoHideExpired || !it.isExpired() }
      .filter {
        searchQuery.isBlank() ||
          it.name.contains(searchQuery, ignoreCase = true) ||
          it.host.contains(searchQuery, ignoreCase = true) ||
          it.description.contains(searchQuery, ignoreCase = true) ||
          it.subProtocol.contains(searchQuery, ignoreCase = true) ||
          it.slowDnsNameserver.contains(searchQuery, ignoreCase = true)
      }
      .let { list ->
        if (sortByLatency) {
          list.sortedBy { ping -> if (ping.lastPingMs != null && ping.lastPingMs > 0) ping.lastPingMs else 99999 }
        } else {
          list
        }
      }
  }

  val grouped = remember(filtered, effectiveCategory) {
    if (effectiveCategory == TunnelCategory.MY_CONFIGS) {
      if (filtered.isEmpty()) emptyMap() else mapOf("MY CONFIGS" to filtered)
    } else {
      filtered.groupBy { it.countryGroup.ifBlank { "${it.countryCode} CONFIGS" } }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
      .padding(top = 8.dp),
  ) {
    // Top bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Configs",
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onAddConfigClick,
          modifier = Modifier.testTag("add_config_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.AddCircleOutline,
            contentDescription = "Add Config",
            tint = colors.emerald,
          )
        }
        IconButton(
          onClick = onReloadClick,
          modifier = Modifier.testTag("reload_configs_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Reload Configs",
            tint = colors.emerald,
          )
        }
        IconButton(
          onClick = { showFileSheet = true },
          modifier = Modifier.testTag("import_export_sheet_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.SwapVert,
            contentDescription = "Import Export or Sort",
            tint = colors.emerald,
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // Search bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = null,
          tint = colors.textMuted,
          modifier = Modifier.size(18.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
          if (searchQuery.isEmpty()) {
            Text(
              text = "Search configs...",
              color = colors.textDim,
              fontSize = 14.sp,
            )
          }
          BasicTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            textStyle = TextStyle(
              color = colors.textPrimary,
              fontSize = 14.sp,
              fontFamily = InterFontFamily,
            ),
            cursorBrush = SolidColor(colors.emerald),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("search_configs_input"),
          )
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // Tunnels / VIP segmented toggle (plus My Configs only when user adds/imports custom configs)
    val visibleTabs = remember(hasMyConfigs) {
      buildList {
        if (hasMyConfigs) add(Triple(TunnelCategory.MY_CONFIGS, "My Configs", Icons.Filled.Person))
        add(Triple(TunnelCategory.TUNNELS, "Tunnels", Icons.Filled.Verified))
        add(Triple(TunnelCategory.VIP, "VIP", Icons.Filled.WorkspacePremium))
      }
    }
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(4.dp),
      ) {
        visibleTabs.forEach { (cat, label, icon) ->
          val active = effectiveCategory == cat
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(13.dp))
              .background(if (active) colors.emerald else Color.Transparent)
              .clickable { onSelectCategory(cat) }
              .padding(vertical = 10.dp)
              .testTag("category_${cat.name.lowercase()}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = label,
              tint = if (active) Color(0xFF041209) else colors.textMuted,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = label,
              color = if (active) Color(0xFF041209) else colors.textMuted,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              fontFamily = SpaceGroteskFontFamily,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    if (grouped.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = if (effectiveCategory == TunnelCategory.MY_CONFIGS) Icons.Filled.Person else Icons.Filled.Dns,
            contentDescription = null,
            tint = colors.textDim,
            modifier = Modifier.size(44.dp),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = if (effectiveCategory == TunnelCategory.MY_CONFIGS) {
              "No custom configs saved yet"
            } else {
              "No configs in this tab yet"
            },
            color = colors.textMuted,
            fontSize = 14.sp,
          )
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = onAddConfigClick,
            colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
          ) {
            Text("Add Config", fontWeight = FontWeight.Bold)
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        grouped.forEach { (groupTitle, itemsInGroup) ->
          item(key = "header_$groupTitle") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (effectiveCategory == TunnelCategory.MY_CONFIGS) {
                  Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                  )
                } else {
                  CountryFlagBadge(itemsInGroup.firstOrNull()?.countryCode ?: "BD")
                }
                Text(
                  text = groupTitle.uppercase(),
                  color = colors.textMuted,
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  letterSpacing = 1.sp,
                )
                Surface(
                  shape = CircleShape,
                  color = colors.emeraldContainer,
                  border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.5f)),
                ) {
                  Text(
                    text = "${itemsInGroup.size}",
                    color = colors.emerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textMuted,
              )
            }
          }

          items(itemsInGroup, key = { it.id }) { config ->
            ConfigItemCard(
              config = config,
              isSelected = config.id == settings.selectedConfigId,
              isMyConfig = effectiveCategory == TunnelCategory.MY_CONFIGS,
              isVipLocked = config.category == TunnelCategory.VIP.name && !isVipApproved,
              onSelect = { onSelectConfig(config) },
              onOpenActions = { onOpenConfigActions(config) },
            )
          }
        }

        item { Spacer(Modifier.height(12.dp)) }
      }
    }
  }

  if (showFileSheet) {
    ModalBottomSheet(
      onDismissRequest = { showFileSheet = false },
      containerColor = colors.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SheetActionRow(
          icon = Icons.Filled.Description,
          title = "Import from file",
          subtitle = ".nt / .dark / .nxt / .ovpn / backup",
          onClick = {
            showFileSheet = false
            onImportFromFileClick()
          },
        )
        SheetActionRow(
          icon = Icons.Filled.FileUpload,
          title = "Export configs...",
          subtitle = "One .nxt bundle of your custom configs",
          onClick = {
            showFileSheet = false
            onExportConfigsClick()
          },
        )
        SheetActionRow(
          icon = Icons.Filled.SwapVert,
          title = if (sortByLatency) "Sort by Newest" else "Sort by Fastest Ping",
          subtitle = "Toggle config list ordering",
          onClick = {
            showFileSheet = false
            onToggleSort()
          },
        )
      }
    }
  }
}

@Composable
private fun ConfigItemCard(
  config: TunnelConfig,
  isSelected: Boolean,
  isMyConfig: Boolean,
  isVipLocked: Boolean,
  onSelect: () -> Unit,
  onOpenActions: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val showEndpointAndMenu = isMyConfig && !config.isLocked

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onSelect)
      .testTag("config_card_${config.id}"),
    shape = RoundedCornerShape(18.dp),
    color = colors.card,
    border = BorderStroke(
      width = if (isSelected) 1.5.dp else 1.dp,
      color = if (isSelected) colors.emerald else colors.cardBorder,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(13.dp),
        color = colors.emeraldContainer,
        border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (isMyConfig) {
            Icon(
              imageVector = Icons.Filled.Storage,
              contentDescription = null,
              tint = colors.limeCore,
              modifier = Modifier.size(22.dp),
            )
          } else {
            CountryFlagBadge(config.countryCode, fontSize = 22.sp)
          }
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = config.name,
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isVipLocked || config.isLocked) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Locked",
              tint = colors.amber,
              modifier = Modifier.size(14.dp),
            )
          }
        }

        if (!isMyConfig) {
          val bengaliTagline = config.description.takeIf { desc ->
            desc.any { it in '\u0980'..'\u09FF' }
          } ?: "রবি- এয়ারটেল ফ্রি ইন্টারনেট"
          Spacer(Modifier.height(3.dp))
          Text(
            text = bengaliTagline,
            color = colors.textMuted,
            fontFamily = HindSiliguriFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          config.protocolChips().take(3).forEachIndexed { idx, chip ->
            ProtocolChip(text = chip, kind = idx)
          }
        }

        val ping = config.lastPingMs
        if (showEndpointAndMenu) {
          Spacer(Modifier.height(6.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = config.displayEndpoint(),
              color = colors.textMuted,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (ping != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (ping > 0) colors.emerald else colors.amber)
                )
                Text(
                  text = if (ping > 0) "${ping}ms" else "--",
                  color = if (ping > 0) colors.emerald else colors.amber,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 11.sp,
                )
              }
            }
          }
        }
      }

      if (showEndpointAndMenu) {
        IconButton(
          onClick = onOpenActions,
          modifier = Modifier.testTag("config_more_${config.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = "Config options",
            tint = colors.textMuted,
          )
        }
      } else {
        val ping = config.lastPingMs
        if (ping != null) {
          Spacer(Modifier.width(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (ping > 0) colors.emerald else colors.amber)
            )
            Text(
              text = if (ping > 0) "${ping}ms" else "--",
              color = if (ping > 0) colors.emerald else colors.amber,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SheetActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = colors.cardElevated,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.emeraldContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = colors.emerald)
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(subtitle, color = colors.textMuted, fontSize = 12.sp)
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = colors.textDim,
      )
    }
  }
}
