package com.example.ui.screens

import android.app.DatePickerDialog
import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.text.HtmlCompat
import com.example.data.DeviceIdentity
import com.example.data.ShareExportDestination
import com.example.data.ShareProtectionOptions
import com.example.data.TunnelConfig
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val SheetSurfaceDark = Color(0xFF141B16)
private val DialogSurfaceDark = Color(0xFF141B16)
private val DialogBorderDark = Color(0xFF243228)
private val FieldSurfaceDark = Color(0xFF18201B)
private val FieldBorderDark = Color(0xFF2B392F)
private val GradientCardStartDark = Color(0xFF122319)
private val GradientCardEndDark = Color(0xFF0D3920)
private val GradientCardBorderDark = Color(0xFF1E5736)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigActionsBottomSheet(
  config: TunnelConfig,
  onDismiss: () -> Unit,
  onShareClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val sheetBg = if (colors.isDark) SheetSurfaceDark else colors.card

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = sheetBg,
    scrimColor = Color.Black.copy(alpha = 0.68f),
    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 14.dp)
          .width(38.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(if (colors.isDark) Color(0xFF4F5D53) else colors.cardBorder),
      )
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.size(44.dp),
          shape = CircleShape,
          color = if (colors.isDark) Color(0xFF0E2C1B) else colors.emeraldContainer,
          border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF1E6A40) else colors.emerald.copy(alpha = 0.5f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Tune,
              contentDescription = null,
              tint = colors.emerald,
              modifier = Modifier.size(21.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = config.name,
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${config.subProtocol.ifBlank { config.protocolEngine }} • ${config.network}",
            color = colors.textMuted,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      GradientActionRowCard(
        icon = Icons.Filled.FileUpload,
        iconTint = colors.emerald,
        iconBoxBg = if (colors.isDark) Color(0xFF123822) else colors.emeraldContainer,
        iconBoxBorder = if (colors.isDark) Color(0xFF216E42) else colors.emerald.copy(alpha = 0.5f),
        title = "Share",
        subtitle = "Protected share link, .nt or .dark file",
        testTag = "config_sheet_share",
        onClick = onShareClick,
      )
      GradientActionRowCard(
        icon = Icons.Filled.Edit,
        iconTint = if (colors.isDark) Color(0xFFD6E0DA) else colors.textPrimary,
        iconBoxBg = if (colors.isDark) Color(0xFF222A25) else colors.cardElevated,
        iconBoxBorder = if (colors.isDark) Color(0xFF39463E) else colors.cardBorder,
        title = "Edit",
        subtitle = "Name, endpoint & DPI options",
        testTag = "config_sheet_edit",
        onClick = onEditClick,
      )
      GradientActionRowCard(
        icon = Icons.Filled.DeleteOutline,
        iconTint = colors.amber,
        iconBoxBg = if (colors.isDark) Color(0xFF33260C) else colors.amber.copy(alpha = 0.14f),
        iconBoxBorder = if (colors.isDark) Color(0xFF7D5C14) else colors.amber.copy(alpha = 0.55f),
        title = "Delete",
        subtitle = "Remove from this device",
        testTag = "config_sheet_delete",
        onClick = onDeleteClick,
      )
    }
  }
}

@Composable
private fun GradientActionRowCard(
  icon: ImageVector,
  iconTint: Color,
  iconBoxBg: Color,
  iconBoxBorder: Color,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val shape = RoundedCornerShape(18.dp)
  val borderColor = if (colors.isDark) GradientCardBorderDark else colors.cardBorder
  val cardBrush = if (colors.isDark) {
    Brush.horizontalGradient(listOf(GradientCardStartDark, GradientCardEndDark))
  } else {
    SolidColor(colors.cardElevated)
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(brush = cardBrush, shape = shape)
      .border(width = 1.dp, color = borderColor, shape = shape)
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 14.dp, vertical = 13.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(38.dp),
        shape = RoundedCornerShape(11.dp),
        color = iconBoxBg,
        border = BorderStroke(1.dp, iconBoxBorder),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(19.dp),
          )
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
        )
        Text(
          text = subtitle,
          color = colors.textMuted,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = colors.textMuted,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun DeleteConfigConfirmDialog(
  config: TunnelConfig,
  onDismiss: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val dialogBg = if (colors.isDark) DialogSurfaceDark else colors.card
  val dialogBorder = if (colors.isDark) DialogBorderDark else colors.cardBorder

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.68f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .padding(horizontal = 28.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(26.dp),
        color = dialogBg,
        border = BorderStroke(1.dp, dialogBorder),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = if (colors.isDark) Color(0xFF2E220A) else colors.amber.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF835E12) else colors.amber.copy(alpha = 0.5f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = colors.amber,
                modifier = Modifier.size(26.dp),
              )
            }
          }

          Text(
            text = "Delete config?",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            textAlign = TextAlign.Center,
          )

          Text(
            text = "\"${config.name}\" will be removed from this device.",
            color = colors.textMuted,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = onDismiss,
              modifier = Modifier
                .height(44.dp)
                .testTag("delete_confirm_cancel"),
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 22.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (colors.isDark) Color(0xFF252D27) else colors.cardElevated,
                contentColor = colors.textPrimary,
              ),
            ) {
              Text("Cancel", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }
            OutlinedButton(
              onClick = onConfirmDelete,
              modifier = Modifier
                .height(44.dp)
                .testTag("delete_confirm_delete"),
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 24.dp),
              border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF9C6E18) else colors.amber),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (colors.isDark) Color(0xFF31240C) else colors.amber.copy(alpha = 0.14f),
                contentColor = colors.amber,
              ),
            ) {
              Text("Delete", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProtectedShareOptionsDialog(
  config: TunnelConfig,
  initialOptions: ShareProtectionOptions,
  onDismiss: () -> Unit,
  onContinue: (ShareProtectionOptions) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val context = LocalContext.current
  val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val dialogBg = if (colors.isDark) DialogSurfaceDark else colors.card
  val dialogBorder = if (colors.isDark) DialogBorderDark else colors.cardBorder
  val myHwid = remember { DeviceIdentity.getHardwareId(context) }

  var fileName by remember(config.id) {
    mutableStateOf(initialOptions.fileName.ifBlank { config.name })
  }
  var lockAllManual by remember(config.id) { mutableStateOf(initialOptions.lockAll) }
  var bindHwid by remember(config.id) { mutableStateOf(initialOptions.bindHwid) }
  var boundHwidText by remember(config.id) { mutableStateOf(initialOptions.boundHardwareId) }
  var usePassword by remember(config.id) { mutableStateOf(initialOptions.usePassword) }
  var password by remember(config.id) { mutableStateOf(initialOptions.password) }
  var showPassword by remember { mutableStateOf(false) }
  var useExpiry by remember(config.id) { mutableStateOf(initialOptions.useExpiry) }
  var expiryMillis by remember(config.id) { mutableLongStateOf(initialOptions.expiryDateMillis) }
  var blockRoot by remember(config.id) { mutableStateOf(initialOptions.blockRoot) }
  var blockApp by remember(config.id) { mutableStateOf(initialOptions.blockApp) }
  var blockedPackagesText by remember(config.id) { mutableStateOf(initialOptions.blockedPackagesText) }
  var useHtmlNote by remember(config.id) { mutableStateOf(initialOptions.useHtmlNote) }
  var htmlNoteText by remember(config.id) { mutableStateOf(initialOptions.htmlNoteText) }
  var inlineError by remember { mutableStateOf<String?>(null) }

  val hasProtectionRule = bindHwid || usePassword || useExpiry || blockRoot || blockApp
  val effectiveLockAll = lockAllManual || hasProtectionRule

  val openDatePicker: () -> Unit = {
    val cal = Calendar.getInstance().apply { timeInMillis = expiryMillis }
    val picker = DatePickerDialog(
      context,
      { _, year, month, dayOfMonth ->
        val selectedCal = Calendar.getInstance().apply {
          set(Calendar.YEAR, year)
          set(Calendar.MONTH, month)
          set(Calendar.DAY_OF_MONTH, dayOfMonth)
          set(Calendar.HOUR_OF_DAY, 23)
          set(Calendar.MINUTE, 59)
          set(Calendar.SECOND, 59)
          set(Calendar.MILLISECOND, 999)
        }
        expiryMillis = selectedCal.timeInMillis
      },
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH),
      cal.get(Calendar.DAY_OF_MONTH),
    )
    picker.datePicker.minDate = System.currentTimeMillis() - 1_000L
    picker.show()
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.68f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .imePadding()
        .padding(horizontal = 20.dp, vertical = 20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp)
          .heightIn(max = 700.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(26.dp),
        color = dialogBg,
        border = BorderStroke(1.dp, dialogBorder),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
          Text(
            text = "Share \"${config.name}\"",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = "All options are optional — pick any combination.",
            color = colors.textMuted,
            fontSize = 12.5.sp,
          )
          Spacer(Modifier.height(10.dp))

          Column(
            modifier = Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "File name (without extension)",
              color = colors.textPrimary.copy(alpha = 0.88f),
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.5.sp,
            )
            ShareInputBox(
              value = fileName,
              onValueChange = { fileName = it },
              placeholder = config.name,
              singleLine = true,
              testTag = "share_filename_input",
            )

            Spacer(Modifier.height(2.dp))

            ShareCheckboxRow(
              title = "Lock All",
              subtitle = if (hasProtectionRule) {
                "Auto-enabled: a protection option makes it read-only"
              } else {
                "Read-only after import — fields cannot be edited"
              },
              checked = effectiveLockAll,
              enabled = !hasProtectionRule,
              testTag = "share_opt_lock_all",
              onToggle = {
                if (!hasProtectionRule) lockAllManual = !lockAllManual
              },
            )

            ShareCheckboxRow(
              title = "HWID",
              subtitle = "Bound to target Hardware ID — other devices cannot open it",
              checked = bindHwid,
              testTag = "share_opt_hwid",
              onToggle = {
                bindHwid = !bindHwid
                inlineError = null
              },
            )
            AnimatedVisibility(visible = bindHwid) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ShareInputBox(
                  value = boundHwidText,
                  onValueChange = {
                    boundHwidText = it
                    inlineError = null
                  },
                  placeholder = "Paste Hardware ID or Device Key (from My Access)",
                  singleLine = true,
                  monoFont = true,
                  testTag = "share_hwid_input",
                  trailingContent = {
                    Surface(
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                          boundHwidText = myHwid
                          inlineError = null
                        }
                        .testTag("share_hwid_use_mine"),
                      shape = RoundedCornerShape(8.dp),
                      color = colors.emeraldContainer,
                      border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
                    ) {
                      Text(
                        text = "My ID",
                        color = colors.emerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                      )
                    }
                  },
                )
              }
            }

            ShareCheckboxRow(
              title = "Password",
              subtitle = "Recipient must enter it to import",
              checked = usePassword,
              testTag = "share_opt_password",
              onToggle = {
                usePassword = !usePassword
                inlineError = null
              },
            )
            AnimatedVisibility(visible = usePassword) {
              Box(modifier = Modifier.padding(start = 4.dp)) {
                ShareInputBox(
                  value = password,
                  onValueChange = {
                    password = it
                    inlineError = null
                  },
                  placeholder = "share password",
                  singleLine = true,
                  isPassword = !showPassword,
                  testTag = "share_password_input",
                  trailingContent = {
                    IconButton(
                      onClick = { showPassword = !showPassword },
                      modifier = Modifier.size(32.dp),
                    ) {
                      Icon(
                        imageVector = if (showPassword) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  },
                )
              }
            }

            ShareCheckboxRow(
              title = "Expired",
              subtitle = "Unusable after the picked date",
              checked = useExpiry,
              testTag = "share_opt_expired",
              onToggle = { useExpiry = !useExpiry },
            )
            AnimatedVisibility(visible = useExpiry) {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 4.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(onClick = openDatePicker)
                  .testTag("share_expiry_date_button"),
                shape = RoundedCornerShape(14.dp),
                color = if (colors.isDark) FieldSurfaceDark else colors.cardElevated,
                border = BorderStroke(1.dp, if (colors.isDark) FieldBorderDark else colors.cardBorder),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = dateFormat.format(Date(expiryMillis)),
                    color = colors.textPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                  )
                  Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = "Pick expiry date",
                    tint = colors.emerald,
                    modifier = Modifier.size(19.dp),
                  )
                }
              }
            }

            ShareCheckboxRow(
              title = "Block Root",
              subtitle = "Refuses to import on rooted devices",
              checked = blockRoot,
              testTag = "share_opt_block_root",
              onToggle = { blockRoot = !blockRoot },
            )

            ShareCheckboxRow(
              title = "Block Application",
              subtitle = "Refuses to import when listed packages are installed",
              checked = blockApp,
              testTag = "share_opt_block_app",
              onToggle = {
                blockApp = !blockApp
                inlineError = null
              },
            )
            AnimatedVisibility(visible = blockApp) {
              Box(modifier = Modifier.padding(start = 4.dp)) {
                ShareInputBox(
                  value = blockedPackagesText,
                  onValueChange = {
                    blockedPackagesText = it
                    inlineError = null
                  },
                  placeholder = "com.example.app\n(one package name per line)",
                  singleLine = false,
                  monoFont = true,
                  minHeightDp = 76,
                  testTag = "share_blocked_pkgs_input",
                )
              }
            }

            ShareCheckboxRow(
              title = "HTML Note",
              subtitle = "A rendered message travels with the share",
              checked = useHtmlNote,
              testTag = "share_opt_html_note",
              onToggle = {
                useHtmlNote = !useHtmlNote
                inlineError = null
              },
            )
            AnimatedVisibility(visible = useHtmlNote) {
              Box(modifier = Modifier.padding(start = 4.dp)) {
                ShareInputBox(
                  value = htmlNoteText,
                  onValueChange = {
                    htmlNoteText = it
                    inlineError = null
                  },
                  placeholder = "<b>bold</b>, <font color='#00E676'>colour</font>...",
                  singleLine = false,
                  minHeightDp = 82,
                  testTag = "share_html_note_input",
                )
              }
            }
          }

          if (!inlineError.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = colors.amber.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.WarningAmber, null, tint = colors.amber, modifier = Modifier.size(16.dp))
                Text(inlineError.orEmpty(), color = colors.textPrimary, fontSize = 12.sp)
              }
            }
          }

          Spacer(Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
          ) {
            Button(
              onClick = onDismiss,
              modifier = Modifier
                .height(44.dp)
                .testTag("share_options_cancel"),
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 22.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (colors.isDark) Color(0xFF252D27) else colors.cardElevated,
                contentColor = colors.textPrimary,
              ),
            ) {
              Text("Cancel", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }
            Button(
              onClick = {
                when {
                  bindHwid && boundHwidText.trim().isBlank() -> {
                    inlineError = "Enter target Hardware ID / Device Key or tap My ID"
                  }
                  usePassword && password.isBlank() -> {
                    inlineError = "Enter a share password or uncheck Password"
                  }
                  blockApp && blockedPackagesText.lineSequence().none { it.isNotBlank() } -> {
                    inlineError = "Enter at least one package name or uncheck Block Application"
                  }
                  useHtmlNote && htmlNoteText.isBlank() -> {
                    inlineError = "Enter an HTML note or uncheck HTML Note"
                  }
                  else -> {
                    onContinue(
                      ShareProtectionOptions(
                        fileName = fileName.ifBlank { config.name },
                        lockAll = effectiveLockAll,
                        bindHwid = bindHwid,
                        boundHardwareId = boundHwidText.trim(),
                        usePassword = usePassword,
                        password = password,
                        useExpiry = useExpiry,
                        expiryDateMillis = expiryMillis,
                        blockRoot = blockRoot,
                        blockApp = blockApp,
                        blockedPackagesText = blockedPackagesText,
                        useHtmlNote = useHtmlNote,
                        htmlNoteText = htmlNoteText,
                      ),
                    )
                  }
                }
              },
              modifier = Modifier
                .height(44.dp)
                .testTag("share_options_continue"),
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 24.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emerald,
                contentColor = Color(0xFF041209),
              ),
            ) {
              Text("Continue", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ShareInputBox(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  singleLine: Boolean,
  isPassword: Boolean = false,
  monoFont: Boolean = false,
  minHeightDp: Int = 46,
  testTag: String,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val colors = LocalNexoraColors.current
  val boxBg = if (colors.isDark) FieldSurfaceDark else colors.cardElevated
  val boxBorder = if (colors.isDark) FieldBorderDark else colors.cardBorder

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = minHeightDp.dp),
    shape = RoundedCornerShape(14.dp),
    color = boxBg,
    border = BorderStroke(1.dp, boxBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(modifier = Modifier.weight(1f)) {
        if (value.isEmpty()) {
          Text(
            text = placeholder,
            color = colors.textDim,
            fontFamily = if (monoFont) JetBrainsMonoFontFamily else InterFontFamily,
            fontSize = 13.sp,
            maxLines = if (singleLine) 1 else 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          singleLine = singleLine,
          maxLines = if (singleLine) 1 else 5,
          visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
          textStyle = TextStyle(
            color = colors.textPrimary,
            fontFamily = if (monoFont) JetBrainsMonoFontFamily else InterFontFamily,
            fontSize = 13.5.sp,
          ),
          cursorBrush = SolidColor(colors.emerald),
          modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        )
      }
      if (trailingContent != null) {
        trailingContent()
      }
    }
  }
}

@Composable
private fun ShareCheckboxRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean = true,
  testTag: String,
  onToggle: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(enabled = enabled, onClick = onToggle)
      .padding(vertical = 3.dp, horizontal = 2.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val boxShape = RoundedCornerShape(6.dp)
    Box(
      modifier = Modifier
        .size(20.dp)
        .clip(boxShape)
        .background(
          when {
            checked && enabled -> colors.emerald
            checked -> colors.emerald.copy(alpha = 0.85f)
            else -> Color.Transparent
          }
        )
        .border(
          width = 1.5.dp,
          color = if (checked) Color.Transparent else Color(0xFF4F5D53),
          shape = boxShape,
        ),
      contentAlignment = Alignment.Center,
    ) {
      if (checked) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = null,
          tint = Color(0xFF041209),
          modifier = Modifier.size(14.dp),
        )
      }
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
      )
      Text(
        text = subtitle,
        color = colors.textMuted,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportFormatBottomSheet(
  config: TunnelConfig,
  onDismiss: () -> Unit,
  onSelectDestination: (ShareExportDestination) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val sheetBg = if (colors.isDark) SheetSurfaceDark else colors.card

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = sheetBg,
    scrimColor = Color.Black.copy(alpha = 0.68f),
    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 14.dp)
          .width(38.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(if (colors.isDark) Color(0xFF4F5D53) else colors.cardBorder),
      )
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.size(44.dp),
          shape = CircleShape,
          color = if (colors.isDark) Color(0xFF0E2C1B) else colors.emeraldContainer,
          border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF1E6A40) else colors.emerald.copy(alpha = 0.5f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.FileUpload,
              contentDescription = null,
              tint = colors.emerald,
              modifier = Modifier.size(21.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Share ${config.name}",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Choose how this protected config should leave the app.",
            color = colors.textMuted,
            fontSize = 12.sp,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ExportOptionTileCard(
          modifier = Modifier.weight(1f),
          icon = Icons.Filled.Download,
          title = "Save File",
          subtitle = "Create an importable .nt file",
          testTag = "export_save_nt_file",
          onClick = { onSelectDestination(ShareExportDestination.NT_FILE) },
        )
        ExportOptionTileCard(
          modifier = Modifier.weight(1f),
          icon = Icons.Filled.Description,
          title = "Share Text",
          subtitle = "Send through chat or notes",
          testTag = "export_share_text",
          onClick = { onSelectDestination(ShareExportDestination.SHARE_TEXT) },
        )
      }

      ExportOptionTileCard(
        modifier = Modifier.fillMaxWidth(),
        icon = Icons.Filled.Lock,
        title = "Save DarkTunnel File",
        subtitle = "Export compatible locked .dark format",
        testTag = "export_save_dark_file",
        onClick = { onSelectDestination(ShareExportDestination.DARK_FILE) },
      )
    }
  }
}

@Composable
private fun ExportOptionTileCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  val shape = RoundedCornerShape(18.dp)
  val borderColor = if (colors.isDark) GradientCardBorderDark else colors.cardBorder
  val cardBrush = if (colors.isDark) {
    Brush.horizontalGradient(listOf(GradientCardStartDark, GradientCardEndDark))
  } else {
    SolidColor(colors.cardElevated)
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(brush = cardBrush, shape = shape)
      .border(width = 1.dp, color = borderColor, shape = shape)
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 12.dp, vertical = 14.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        modifier = Modifier.size(36.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (colors.isDark) Color(0xFF123C24) else colors.emeraldContainer,
        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF216E42) else colors.emerald.copy(alpha = 0.5f)),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = colors.emerald,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 14.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          color = colors.textMuted,
          fontSize = 11.sp,
          lineHeight = 14.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun ImportPasswordDialog(
  wrongPassword: Boolean,
  onDismiss: () -> Unit,
  onSubmitPassword: (String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val dialogBg = if (colors.isDark) DialogSurfaceDark else colors.card
  val dialogBorder = if (colors.isDark) DialogBorderDark else colors.cardBorder
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.68f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .imePadding()
        .padding(horizontal = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 390.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(26.dp),
        color = dialogBg,
        border = BorderStroke(1.dp, dialogBorder),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            color = if (colors.isDark) Color(0xFF0E2C1B) else colors.emeraldContainer,
            border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF1E6A40) else colors.emerald.copy(alpha = 0.5f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(23.dp),
              )
            }
          }

          Text(
            text = "Password Required",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
          )
          Text(
            text = "This shared configuration is encrypted. Enter its password to import.",
            color = colors.textMuted,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp,
          )

          if (wrongPassword) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              color = colors.crimson.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, colors.crimson.copy(alpha = 0.5f)),
            ) {
              Text(
                text = "Incorrect password. Please try again.",
                color = colors.crimson,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }

          ShareInputBox(
            value = password,
            onValueChange = { password = it },
            placeholder = "Enter share password",
            singleLine = true,
            isPassword = !showPassword,
            testTag = "import_password_input",
            trailingContent = {
              IconButton(
                onClick = { showPassword = !showPassword },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = if (showPassword) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                  contentDescription = if (showPassword) "Hide password" else "Show password",
                  tint = colors.textMuted,
                  modifier = Modifier.size(18.dp),
                )
              }
            },
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
          ) {
            Button(
              onClick = onDismiss,
              modifier = Modifier.height(44.dp),
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 22.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (colors.isDark) Color(0xFF252D27) else colors.cardElevated,
                contentColor = colors.textPrimary,
              ),
            ) {
              Text("Cancel", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }
            Button(
              onClick = { onSubmitPassword(password) },
              enabled = password.isNotBlank(),
              modifier = Modifier
                .height(44.dp)
                .testTag("import_password_unlock_button"),
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 24.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emerald,
                contentColor = Color(0xFF041209),
              ),
            ) {
              Text("Unlock", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ImportedHtmlNoteDialog(
  configName: String,
  htmlNote: String,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val dialogBg = if (colors.isDark) DialogSurfaceDark else colors.card
  val dialogBorder = if (colors.isDark) DialogBorderDark else colors.cardBorder
  val primaryTextArgb = colors.textPrimary.toArgb()
  val emeraldArgb = colors.emerald.toArgb()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.68f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .padding(horizontal = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 410.dp)
          .heightIn(max = 560.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(26.dp),
        color = dialogBg,
        border = BorderStroke(1.dp, dialogBorder),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = if (colors.isDark) Color(0xFF0E2C1B) else colors.emeraldContainer,
            border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF1E6A40) else colors.emerald.copy(alpha = 0.5f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Config Note",
              color = colors.textPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp,
            )
            if (configName.isNotBlank()) {
              Text(
                text = configName,
                color = colors.emerald,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false),
            shape = RoundedCornerShape(16.dp),
            color = if (colors.isDark) FieldSurfaceDark else colors.cardElevated,
            border = BorderStroke(1.dp, if (colors.isDark) FieldBorderDark else colors.cardBorder),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            ) {
              AndroidView(
                factory = { ctx ->
                  TextView(ctx).apply {
                    movementMethod = LinkMovementMethod.getInstance()
                    setLineSpacing(0f, 1.25f)
                    textSize = 14f
                  }
                },
                update = { tv ->
                  tv.setTextColor(primaryTextArgb)
                  tv.setLinkTextColor(emeraldArgb)
                  tv.text = HtmlCompat.fromHtml(
                    htmlNote.replace("\n", "<br>"),
                    HtmlCompat.FROM_HTML_MODE_COMPACT,
                  )
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          Button(
            onClick = onDismiss,
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp)
              .testTag("imported_html_note_ok"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = colors.emerald,
              contentColor = Color(0xFF041209),
            ),
          ) {
            Text("OK", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
