package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.RouteAction
import com.example.data.RouteRule
import com.example.data.TunnelSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun RouteRulesScreen(
  settings: TunnelSettings,
  onUpdateSettings: ((TunnelSettings) -> TunnelSettings) -> Unit,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  var showAddDialog by remember { mutableStateOf(false) }

  val orderedRules = remember(settings.routeRules) {
    val ipCidrRegex = Regex("^([0-9a-fA-F:.]+)(/\\d{1,3})?$")
    val domains = settings.routeRules.filter { !ipCidrRegex.matches(it.match.trim()) || (!it.match.contains(":") && it.match.any(Char::isLetter)) }
    val ips = settings.routeRules.filter { it !in domains }
    domains + ips
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      SubScreenHeader("Route Rules", onBack)

      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.emeraldContainer.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = colors.emerald,
            modifier = Modifier
              .padding(top = 2.dp)
              .size(18.dp),
          )
          Text(
            text = "Rules apply before the default proxy route on the next connection. Domains are grouped first, then IPs; they are built into the v2ray config, so SSH and OpenVPN ignore them.",
            color = colors.textPrimary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
          )
        }
      }

      if (orderedRules.isEmpty()) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.size(68.dp),
              shape = CircleShape,
              color = colors.emeraldContainer,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.AltRoute, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(30.dp))
              }
            }
            Text(
              text = "No rules yet",
              color = colors.textPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
            )
            Text(
              text = "Add a domain, geosite, IP or CIDR to send it around the tunnel or drop it entirely.",
              color = colors.textMuted,
              fontSize = 12.5.sp,
              lineHeight = 17.sp,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = { showAddDialog = true },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
              modifier = Modifier.testTag("route_rules_empty_add_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Add rule", fontWeight = FontWeight.Bold)
            }
          }
        }
      } else {
        Spacer(Modifier.height(12.dp))
        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 16.dp),
          contentPadding = PaddingValues(bottom = 84.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(orderedRules, key = { it.id }) { rule ->
            val isBlock = rule.action == RouteAction.BLOCK
            val accent = if (isBlock) colors.amber else colors.emerald
            val pillBg = if (isBlock) colors.amber.copy(alpha = 0.16f) else colors.emeraldContainer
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
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = rule.match,
                    color = colors.textPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                  ) {
                    Text(
                      text = rule.action.label,
                      color = accent,
                      fontSize = 10.5.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                    )
                  }
                }
                IconButton(
                  onClick = {
                    onUpdateSettings { cur ->
                      val next = cur.routeRules.filterNot { it.id == rule.id }
                      cur.copy(
                        routeRules = next,
                        directBlockRule = if (next.isEmpty()) "None" else "${next.size} rule${if (next.size == 1) "" else "s"}",
                      )
                    }
                    onShowToast("Rule removed")
                  },
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete rule", tint = colors.textMuted)
                }
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showAddDialog = true },
      containerColor = colors.emerald,
      contentColor = Color(0xFF041209),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 18.dp, bottom = 18.dp)
        .testTag("add_route_rule_fab"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Text("Add Rule", fontWeight = FontWeight.Bold, fontSize = 14.sp)
      }
    }
  }

  if (showAddDialog) {
    AddRouteRuleDialog(
      onDismiss = { showAddDialog = false },
      onAddRule = { match, action ->
        val newRule = RouteRule(match = match, action = action)
        onUpdateSettings { cur ->
          val next = cur.routeRules + newRule
          cur.copy(
            routeRules = next,
            directBlockRule = "${next.size} rule${if (next.size == 1) "" else "s"}",
          )
        }
        showAddDialog = false
        onShowToast("Added ${action.label} rule for $match")
      },
    )
  }
}

@Composable
private fun AddRouteRuleDialog(
  onDismiss: () -> Unit,
  onAddRule: (String, RouteAction) -> Unit,
) {
  val colors = LocalNexoraColors.current
  var matchInput by remember { mutableStateOf("") }
  var selectedAction by remember { mutableStateOf(RouteAction.DIRECT) }
  var errorText by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 22.dp)
        .widthIn(max = 420.dp),
      shape = RoundedCornerShape(24.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Add Route Rule",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.textMuted)
          }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
          value = matchInput,
          onValueChange = {
            matchInput = it
            errorText = null
          },
          label = { Text("Match") },
          placeholder = { Text("netflix.com") },
          supportingText = {
            Text(
              text = errorText ?: "1.2.3.4/24 · 2606:4700::...",
              color = if (errorText != null) colors.crimson else colors.textMuted,
            )
          },
          isError = errorText != null,
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("route_rule_match_input"),
        )

        Spacer(Modifier.height(6.dp))
        Text(
          text = "Domains, IPs and CIDRs. geosite:/geoip: selectors are NOT accepted — the geo databases are not bundled and a rule using them would break the whole tunnel.",
          color = colors.textMuted,
          fontSize = 11.sp,
          lineHeight = 15.5.sp,
        )

        Spacer(Modifier.height(14.dp))

        // Direct action option
        val directSelected = selectedAction == RouteAction.DIRECT
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { selectedAction = RouteAction.DIRECT },
          shape = RoundedCornerShape(14.dp),
          color = if (directSelected) lerp(colors.cardElevated, colors.emeraldContainer, 0.45f) else colors.cardElevated,
          border = BorderStroke(
            width = if (directSelected) 1.4.dp else 1.dp,
            color = if (directSelected) colors.emerald else colors.cardBorder,
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CallMade,
              contentDescription = null,
              tint = if (directSelected) colors.emerald else colors.textMuted,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Direct",
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
              )
              Text(
                text = "Send this traffic around the tunnel",
                color = colors.textMuted,
                fontSize = 11.5.sp,
              )
            }
          }
        }

        Spacer(Modifier.height(8.dp))

        // Block action option (amber highlight when selected)
        val blockSelected = selectedAction == RouteAction.BLOCK
        val blockAmber = Color(0xFFFFA500)
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { selectedAction = RouteAction.BLOCK },
          shape = RoundedCornerShape(14.dp),
          color = if (blockSelected) lerp(colors.cardElevated, blockAmber, 0.14f) else colors.cardElevated,
          border = BorderStroke(
            width = if (blockSelected) 1.4.dp else 1.dp,
            color = if (blockSelected) blockAmber else colors.cardBorder,
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Block,
              contentDescription = null,
              tint = if (blockSelected) blockAmber else colors.textMuted,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Block",
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
              )
              Text(
                text = "Drop this traffic on the device",
                color = colors.textMuted,
                fontSize = 11.5.sp,
              )
            }
          }
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = {
            val cleaned = matchInput.trim()
            when {
              cleaned.isBlank() -> errorText = "Enter a domain, IP, or CIDR"
              cleaned.startsWith("geosite:", ignoreCase = true) ||
                cleaned.startsWith("geoip:", ignoreCase = true) -> {
                errorText = "geosite:/geoip: selectors are not supported"
              }
              else -> onAddRule(cleaned, selectedAction)
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("confirm_add_route_rule_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add Rule", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        }
      }
    }
  }
}
