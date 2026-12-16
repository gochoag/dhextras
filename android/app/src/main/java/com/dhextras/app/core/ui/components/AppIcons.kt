package com.dhextras.app.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object DhIcons {

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 2.4f,
        builder: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(builder).build()

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 12.5f)
                lineTo(9.5f, 17.5f)
                lineTo(19.5f, 6.5f)
            }
        }
    }

    val Exclamation: ImageVector by lazy {
        strokeIcon("Exclamation") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 13.5f)
                moveTo(12f, 18.2f)
                lineTo(12f, 18.6f)
            }
        }
    }

    val Cross: ImageVector by lazy {
        strokeIcon("Cross") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokeIcon("ArrowBack") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("ChevronLeft") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 5f)
                lineTo(8f, 12f)
                lineTo(15f, 19f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 5f)
                lineTo(16f, 12f)
                lineTo(9f, 19f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("Clock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                close()
                moveTo(12f, 7f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("Calendar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 6f)
                lineTo(20f, 6f)
                lineTo(20f, 20f)
                lineTo(4f, 20f)
                close()
                moveTo(4f, 10.5f)
                lineTo(20f, 10.5f)
                moveTo(8f, 3.5f)
                lineTo(8f, 6.5f)
                moveTo(16f, 3.5f)
                lineTo(16f, 6.5f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 16f)
                lineTo(18f, 10f)
                arcTo(6f, 6f, 0f, false, false, 6f, 10f)
                lineTo(6f, 16f)
                lineTo(4f, 18f)
                lineTo(20f, 18f)
                close()
                moveTo(10f, 21f)
                lineTo(14f, 21f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(19.5f, 6f)
                lineTo(19.5f, 12f)
                curveTo(19.5f, 16.5f, 16.2f, 19.8f, 12f, 21f)
                curveTo(7.8f, 19.8f, 4.5f, 16.5f, 4.5f, 12f)
                lineTo(4.5f, 6f)
                close()
            }
        }
    }

    val User: ImageVector by lazy {
        strokeIcon("User") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(16f, 8f)
                arcTo(4f, 4f, 0f, true, true, 8f, 8f)
                arcTo(4f, 4f, 0f, true, true, 16f, 8f)
                close()
                moveTo(4.5f, 20f)
                curveTo(4.5f, 16.4f, 7.8f, 14f, 12f, 14f)
                curveTo(16.2f, 14f, 19.5f, 16.4f, 19.5f, 20f)
            }
        }
    }

    val Users: ImageVector by lazy {
        strokeIcon("Users") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(13f, 8f)
                arcTo(3.5f, 3.5f, 0f, true, true, 6f, 8f)
                arcTo(3.5f, 3.5f, 0f, true, true, 13f, 8f)
                close()
                moveTo(3f, 19.5f)
                curveTo(3f, 16.5f, 5.8f, 14.5f, 9.5f, 14.5f)
                curveTo(13.2f, 14.5f, 16f, 16.5f, 16f, 19.5f)
                moveTo(16.5f, 6.5f)
                arcTo(2.8f, 2.8f, 0f, false, true, 16.5f, 11.8f)
                moveTo(17.5f, 14.8f)
                curveTo(19.8f, 15.4f, 21f, 17.2f, 21f, 19.5f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 20f)
                lineTo(8.5f, 19f)
                lineTo(19f, 8.5f)
                lineTo(15.5f, 5f)
                lineTo(5f, 15.5f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(9f, 4f)
                lineTo(15f, 4f)
                moveTo(6.5f, 7f)
                lineTo(7.5f, 20f)
                lineTo(16.5f, 20f)
                lineTo(17.5f, 7f)
                moveTo(10f, 11f)
                lineTo(10f, 16.5f)
                moveTo(14f, 11f)
                lineTo(14f, 16.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 12f)
                lineTo(20f, 5f)
                lineTo(16f, 20f)
                lineTo(11.5f, 14f)
                close()
                moveTo(11.5f, 14f)
                lineTo(20f, 5f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        strokeIcon("Copy") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 9f)
                lineTo(19f, 9f)
                lineTo(19f, 20f)
                lineTo(9f, 20f)
                close()
                moveTo(5f, 15f)
                lineTo(5f, 5f)
                lineTo(15f, 5f)
            }
        }
    }

    val Backspace: ImageVector by lazy {
        strokeIcon("Backspace") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 6f)
                lineTo(20f, 6f)
                lineTo(20f, 18f)
                lineTo(9f, 18f)
                lineTo(4f, 12f)
                close()
                moveTo(12f, 9.5f)
                lineTo(16.5f, 14.5f)
                moveTo(16.5f, 9.5f)
                lineTo(12f, 14.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, true, true, 17.6f, 6.4f)
                moveTo(20f, 4f)
                lineTo(20f, 9f)
                lineTo(15f, 9f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("Eye") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.5f, 12f)
                curveTo(5f, 7.5f, 8.5f, 6f, 12f, 6f)
                curveTo(15.5f, 6f, 19f, 7.5f, 21.5f, 12f)
                curveTo(19f, 16.5f, 15.5f, 18f, 12f, 18f)
                curveTo(8.5f, 18f, 5f, 16.5f, 2.5f, 12f)
                close()
                moveTo(14.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 12f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        strokeIcon("EyeOff") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(5.5f, 8.5f)
                curveTo(4.2f, 9.6f, 3.2f, 10.8f, 2.5f, 12f)
                curveTo(5f, 16.5f, 8.5f, 18f, 12f, 18f)
                curveTo(13.8f, 18f, 15.5f, 17.5f, 17f, 16.5f)
                moveTo(9.5f, 6.4f)
                curveTo(10.3f, 6.1f, 11.1f, 6f, 12f, 6f)
                curveTo(15.5f, 6f, 19f, 7.5f, 21.5f, 12f)
                curveTo(20.7f, 13.4f, 19.7f, 14.6f, 18.6f, 15.5f)
            }
        }
    }

    val LogOut: ImageVector by lazy {
        strokeIcon("LogOut") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(10f, 5f)
                lineTo(5f, 5f)
                lineTo(5f, 19f)
                lineTo(10f, 19f)
                moveTo(15f, 8f)
                lineTo(20f, 12f)
                lineTo(15f, 16f)
                moveTo(20f, 12f)
                lineTo(9f, 12f)
            }
        }
    }

    val Key: ImageVector by lazy {
        strokeIcon("Key") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 11f)
                arcTo(4f, 4f, 0f, true, true, 4f, 11f)
                arcTo(4f, 4f, 0f, true, true, 12f, 11f)
                close()
                moveTo(12f, 11f)
                lineTo(20f, 11f)
                lineTo(20f, 14.5f)
                moveTo(16.5f, 11f)
                lineTo(16.5f, 14f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(17f, 10.5f)
                arcTo(6.5f, 6.5f, 0f, true, true, 4f, 10.5f)
                arcTo(6.5f, 6.5f, 0f, true, true, 17f, 10.5f)
                close()
                moveTo(15.5f, 15.5f)
                lineTo(20f, 20f)
            }
        }
    }

    val ListLedger: ImageVector by lazy {
        strokeIcon("ListLedger") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 6f)
                lineTo(19f, 6f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
                moveTo(5f, 18f)
                lineTo(15f, 18f)
            }
        }
    }
}
