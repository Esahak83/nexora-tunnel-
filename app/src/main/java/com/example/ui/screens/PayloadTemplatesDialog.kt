package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PayloadTemplateEntry
import com.example.data.PayloadTemplates
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllPayloadTemplatesDialog(
  onSelectTemplate: (PayloadTemplateEntry) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val sheetBg = if (colors.isDark) Color(0xFF101712) else colors.card
  val sectionHeaderColor = if (colors.isDark) Color(0xFFC2E838) else Color(0xFF4F7A00)

  val grouped = remember {
    PayloadTemplates.all.groupBy { it.category }.entries.toList()
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = sheetBg,
    scrimColor = Color.Black.copy(alpha = 0.65f),
    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 8.dp)
          .width(38.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(if (colors.isDark) Color(0xFF56655A) else colors.cardBorder),
      )
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.84f)
        .navigationBarsPadding()
        .testTag("all_payload_templates_dialog"),
    ) {
      Text(
        text = "Payload templates",
        color = colors.textMuted,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
      )

      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
      ) {
        grouped.forEach { (category, entries) ->
          item(key = "header_$category") {
            Text(
              text = category,
              color = sectionHeaderColor,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
            )
          }

          items(entries, key = { it.id }) { entry ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onSelectTemplate(entry)
                  onDismiss()
                }
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("template_item_${entry.id}"),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = entry.name,
                color = colors.emerald,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = entry.summary,
                color = colors.textMuted,
                fontSize = 12.5.sp,
                lineHeight = 16.5.sp,
              )
              Spacer(Modifier.height(1.dp))
              Text(
                text = entry.template,
                color = colors.textPrimary.copy(alpha = 0.68f),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
