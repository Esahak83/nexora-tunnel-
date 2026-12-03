package androidx.compose.material.icons.automirrored.filled

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

private var _callSplit: ImageVector? = null
val Icons.AutoMirrored.Filled.CallSplit: ImageVector
  get() {
    _callSplit?.let { return it }
    _callSplit = materialIcon(name = "AutoMirrored.Filled.CallSplit", autoMirror = true) {
      materialPath {
        moveTo(14.0f, 4.0f)
        lineToRelative(2.29f, 2.29f)
        lineToRelative(-2.88f, 2.88f)
        lineToRelative(1.42f, 1.42f)
        lineToRelative(2.88f, -2.88f)
        lineTo(20.0f, 10.0f)
        lineTo(20.0f, 4.0f)
        close()
        moveTo(10.0f, 4.0f)
        lineTo(4.0f, 4.0f)
        verticalLineToRelative(6.0f)
        lineToRelative(2.29f, -2.29f)
        lineToRelative(4.71f, 4.7f)
        lineTo(11.0f, 20.0f)
        horizontalLineToRelative(2.0f)
        verticalLineToRelative(-8.41f)
        lineToRelative(-5.29f, -5.3f)
        close()
      }
    }
    return _callSplit!!
  }

private var _helpOutline: ImageVector? = null
val Icons.AutoMirrored.Filled.HelpOutline: ImageVector
  get() {
    _helpOutline?.let { return it }
    _helpOutline = materialIcon(name = "AutoMirrored.Filled.HelpOutline", autoMirror = true) {
      materialPath {
        moveTo(11.0f, 18.0f)
        horizontalLineToRelative(2.0f)
        verticalLineToRelative(-2.0f)
        horizontalLineToRelative(-2.0f)
        verticalLineToRelative(2.0f)
        close()
        moveTo(12.0f, 2.0f)
        curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
        reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
        reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
        reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
        close()
        moveTo(12.0f, 20.0f)
        curveToRelative(-4.41f, 0.0f, -8.0f, -3.59f, -8.0f, -8.0f)
        reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
        reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
        reflectiveCurveToRelative(-3.59f, 8.0f, -8.0f, 8.0f)
        close()
        moveTo(12.0f, 6.0f)
        curveToRelative(-2.21f, 0.0f, -4.0f, 1.79f, -4.0f, 4.0f)
        horizontalLineToRelative(2.0f)
        curveToRelative(0.0f, -1.1f, 0.9f, -2.0f, 2.0f, -2.0f)
        reflectiveCurveToRelative(2.0f, 0.9f, 2.0f, 2.0f)
        curveToRelative(0.0f, 2.0f, -3.0f, 1.75f, -3.0f, 5.0f)
        horizontalLineToRelative(2.0f)
        curveToRelative(0.0f, -2.25f, 3.0f, -2.5f, 3.0f, -5.0f)
        curveToRelative(0.0f, -2.21f, -1.79f, -4.0f, -4.0f, -4.0f)
        close()
      }
    }
    return _helpOutline!!
  }
