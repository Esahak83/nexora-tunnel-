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
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
  onSearchQueryChange: (String) -> Unit,
  onSelectCategory: (TunnelCategory) -> Unit,
  onAddConfigClick: () -> Unit,
  onReloadClick: () -> Unit,
  onToggleSort: () -> Unit,
  onSelectConfig: (TunnelConfig) -> Unit,
  onEditConfig: (TunnelConfig) -> Unit,
  onRenewConfig: (String, Int, String, String, String) -> Unit,
  onShareConfig: (TunnelConfig) -> Unit,
  onDeleteConfig: (TunnelConfig) -> Unit,
  onImportFromFileClick: () -> Unit,
  onExportConfigsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  var showFileSheet by remember { mutableStateOf(false) }
  var renewTarget by remember { mutableStateOf<TunnelConfig?>(null) }

  val filtered = remember(configs, searchQuery, selectedCategory, sortByLatency, settings.autoHideExpired) {
    configs
      .filter { it.category == selectedCategory.name }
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

  val grouped = remember(filtered, selectedCategory) {
    if (selectedCategory == TunnelCategory.MY_CONFIGS) {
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

    // My Configs / Tunnels / VIP 3-Tab Segmented Toggle (Screenshot 2)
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
        listOf(
          Triple(TunnelCategory.MY_CONFIGS, "My Configs", Icons.Filled.Person),
          Triple(TunnelCategory.TUNNELS, "Tunnels", Icons.Filled.Verified),
          Triple(TunnelCategory.VIP, "VIP", Icons.Filled.WorkspacePremium),
        ).forEach { (cat, label, icon) ->
          val active = selectedCategory == cat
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
            imageVector = if (selectedCategory == TunnelCategory.MY_CONFIGS) Icons.Filled.Person else Icons.Filled.Dns,
            contentDescription = null,
            tint = colors.textDim,
            modifier = Modifier.size(44.dp),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = if (selectedCategory == TunnelCategory.MY_CONFIGS) {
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
                if (selectedCategory == TunnelCategory.MY_CONFIGS) {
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
              isMyConfig = selectedCategory == TunnelCategory.MY_CONFIGS,
              onSelect = { onSelectConfig(config) },
              onEdit = { onEditConfig(config) },
              onRenew = { renewTarget = config },
              onShare = { onShareConfig(config) },
              onDelete = { onDeleteConfig(config) },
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
          subtitle = ".nxt / .cfg / .ovpn / backup",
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

  renewTarget?.let { target ->
    RenewServerDialog(
      config = target,
      onDismiss = { renewTarget = null },
      onConfirmRenew = { days, user, pass, key ->
        onRenewConfig(target.id, days, user, pass, key)
        renewTarget = null
      },
    )
  }
}

@Composable
private fun ConfigItemCard(
  config: TunnelConfig,
  isSelected: Boolean,
  isMyConfig: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onRenew: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  var menuExpanded by remember { mutableStateOf(false) }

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
        Text(
          text = config.name,
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          config.protocolChips().take(3).forEachIndexed { idx, chip ->
            ProtocolChip(text = chip, kind = idx)
          }
        }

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
          val ping = config.lastPingMs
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

      Box {
        IconButton(onClick = { menuExpanded = true }) {
          Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = "Config options",
            tint = colors.textMuted,
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("Renew Expiry") },
            leadingIcon = { Icon(Icons.Filled.Autorenew, null) },
            onClick = {
              menuExpanded = false
              onRenew()
            },
          )
          DropdownMenuItem(
            text = { Text("Edit Server") },
            leadingIcon = { Icon(Icons.Filled.Edit, null) },
            onClick = {
              menuExpanded = false
              onEdit()
            },
          )
          DropdownMenuItem(
            text = { Text("Share nexora://") },
            leadingIcon = { Icon(Icons.Filled.Share, null) },
            onClick = {
              menuExpanded = false
              onShare()
            },
          )
          DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) },
            onClick = {
              menuExpanded = false
              onDelete()
            },
          )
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

@Composable
private fun RenewServerDialog(
  config: TunnelConfig,
  onDismiss: () -> Unit,
  onConfirmRenew: (Int, String, String, String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  var extraDays by remember { mutableIntStateOf(7) }
  var username by remember { mutableStateOf(config.sshUsername) }
  var password by remember { mutableStateOf(config.sshPassword) }
  var publicKey by remember { mutableStateOf(config.slowDnsPublicKey) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = {
      Text("Renew ${config.name}", color = colors.textPrimary, fontFamily = SpaceGroteskFontFamily)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Extend expiry duration:", color = colors.textMuted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(3, 5, 7, 30).forEach { days ->
            val selected = extraDays == days
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { extraDays = days },
              color = if (selected) colors.emerald else colors.cardElevated,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "+${days}d",
                color = if (selected) Color(0xFF041209) else colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("New SSH Username (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("New SSH Password (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (config.tunnelOverDns) {
          OutlinedTextField(
            value = publicKey,
            onValueChange = { publicKey = it },
            label = { Text("SlowDNS Public Key") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmRenew(extraDays, username, password, publicKey) },
        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
      ) {
        Text("Renew Now", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = colors.textMuted)
      }
    },
  )
}
