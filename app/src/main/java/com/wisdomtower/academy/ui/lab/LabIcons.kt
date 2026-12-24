package com.wisdomtower.academy.ui.lab

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.model.PartCategory

/**
 * Consistent rounded-line Compose vector icon set drawn from scratch for the Virtual Lab.
 * No third-party icon packs or brand assets required.
 */
object LabIcons {
    private val stroke = SolidColor(Color.Black)

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private fun ImageVector.Builder.strokePath(width: Float = 2f, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = stroke,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    val Back: ImageVector by lazy {
        icon("LabBack") {
            strokePath {
                moveTo(15f, 5f)
                lineTo(8f, 12f)
                lineTo(15f, 19f)
            }
        }
    }

    val Undo: ImageVector by lazy {
        icon("LabUndo") {
            strokePath {
                moveTo(8f, 9f)
                lineTo(4f, 13f)
                lineTo(8f, 17f)
            }
            strokePath {
                moveTo(4f, 13f)
                lineTo(14f, 13f)
                curveTo(17.5f, 13f, 20f, 15.2f, 20f, 18.5f)
            }
        }
    }

    val Redo: ImageVector by lazy {
        icon("LabRedo") {
            strokePath {
                moveTo(16f, 9f)
                lineTo(20f, 13f)
                lineTo(16f, 17f)
            }
            strokePath {
                moveTo(20f, 13f)
                lineTo(10f, 13f)
                curveTo(6.5f, 13f, 4f, 15.2f, 4f, 18.5f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        icon("LabMenu") {
            strokePath { moveTo(5f, 7f); lineTo(19f, 7f) }
            strokePath { moveTo(5f, 12f); lineTo(19f, 12f) }
            strokePath { moveTo(5f, 17f); lineTo(19f, 17f) }
        }
    }

    val Add: ImageVector by lazy {
        icon("LabAdd") {
            strokePath { moveTo(12f, 5f); lineTo(12f, 19f) }
            strokePath { moveTo(5f, 12f); lineTo(19f, 12f) }
        }
    }

    val Wire: ImageVector by lazy {
        icon("LabWire") {
            strokePath {
                moveTo(4f, 17f)
                lineTo(10f, 17f)
                lineTo(10f, 7f)
                lineTo(20f, 7f)
            }
            strokePath(1.8f) {
                moveTo(4f, 17f)
                moveTo(2.5f, 17f)
                lineTo(5.5f, 17f)
            }
            strokePath(1.8f) {
                moveTo(18.5f, 7f)
                lineTo(21.5f, 7f)
            }
        }
    }

    val Scope: ImageVector by lazy {
        icon("LabScope") {
            strokePath(1.9f) {
                moveTo(4f, 5f); lineTo(20f, 5f)
                lineTo(20f, 19f); lineTo(4f, 19f); close()
            }
            strokePath(1.9f) {
                moveTo(6f, 12f)
                lineTo(8.5f, 12f)
                lineTo(10f, 8f)
                lineTo(13f, 16f)
                lineTo(15f, 10f)
                lineTo(16.5f, 12f)
                lineTo(18f, 12f)
            }
        }
    }

    val Tidy: ImageVector by lazy {
        icon("LabTidy") {
            strokePath { moveTo(4f, 7f); lineTo(20f, 7f) }
            strokePath { moveTo(4f, 12f); lineTo(15f, 12f) }
            strokePath { moveTo(4f, 17f); lineTo(11f, 17f) }
            strokePath {
                moveTo(18f, 14f); lineTo(18f, 20f)
                moveTo(15f, 17f); lineTo(21f, 17f)
            }
        }
    }

    val Run: ImageVector by lazy {
        icon("LabRun") {
            strokePath {
                moveTo(7f, 5f)
                lineTo(19f, 12f)
                lineTo(7f, 19f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("LabPause") {
            strokePath(2.4f) { moveTo(8f, 5f); lineTo(8f, 19f) }
            strokePath(2.4f) { moveTo(16f, 5f); lineTo(16f, 19f) }
        }
    }

    val Rotate: ImageVector by lazy {
        icon("LabRotate") {
            strokePath {
                moveTo(18f, 9f)
                curveTo(16.8f, 6.2f, 14f, 4.5f, 11f, 4.8f)
                curveTo(7f, 5.2f, 4f, 8.6f, 4.5f, 12.6f)
                curveTo(4.9f, 16.5f, 8.2f, 19.3f, 12.2f, 19f)
                curveTo(15.2f, 18.8f, 17.7f, 16.9f, 18.8f, 14.3f)
            }
            strokePath {
                moveTo(18.5f, 5.2f); lineTo(18.2f, 9.3f); lineTo(14.3f, 9.1f)
            }
        }
    }

    val Flip: ImageVector by lazy {
        icon("LabFlip") {
            strokePath(1.6f) { moveTo(12f, 4f); lineTo(12f, 20f) }
            strokePath { moveTo(4f, 17f); lineTo(9f, 7f); lineTo(9f, 17f); close() }
            strokePath { moveTo(20f, 17f); lineTo(15f, 7f); lineTo(15f, 17f); close() }
        }
    }

    val Delete: ImageVector by lazy {
        icon("LabDelete") {
            strokePath { moveTo(5f, 7f); lineTo(19f, 7f) }
            strokePath { moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f) }
            strokePath { moveTo(7f, 7f); lineTo(8f, 19.5f); lineTo(16f, 19.5f); lineTo(17f, 7f) }
        }
    }

    val Duplicate: ImageVector by lazy {
        icon("LabDuplicate") {
            strokePath {
                moveTo(9f, 9f); lineTo(19f, 9f); lineTo(19f, 19f); lineTo(9f, 19f); close()
            }
            strokePath {
                moveTo(15f, 9f); lineTo(15f, 5f); lineTo(5f, 5f); lineTo(5f, 15f); lineTo(9f, 15f)
            }
        }
    }

    val EditValue: ImageVector by lazy {
        icon("LabEditValue") {
            strokePath {
                moveTo(5f, 16f); lineTo(15f, 6f); lineTo(18f, 9f); lineTo(8f, 19f); lineTo(5f, 19f); close()
            }
        }
    }

    val Probe: ImageVector by lazy {
        icon("LabProbe") {
            strokePath {
                moveTo(5f, 19f); lineTo(15f, 9f)
                moveTo(13.5f, 7.5f); lineTo(19f, 5f); lineTo(16.5f, 10.5f); close()
            }
        }
    }

    val Cube3D: ImageVector by lazy {
        icon("LabCube3D") {
            strokePath {
                moveTo(12f, 3.5f); lineTo(20f, 8f); lineTo(20f, 16f)
                lineTo(12f, 20.5f); lineTo(4f, 16f); lineTo(4f, 8f); close()
            }
            strokePath(1.6f) { moveTo(4f, 8f); lineTo(12f, 12.5f); lineTo(20f, 8f) }
            strokePath(1.6f) { moveTo(12f, 12.5f); lineTo(12f, 20.5f) }
        }
    }

    val Schematic: ImageVector by lazy {
        icon("LabSchematic") {
            strokePath {
                moveTo(3f, 12f); lineTo(7f, 12f); lineTo(8.5f, 8f)
                lineTo(11f, 16f); lineTo(13.5f, 8f); lineTo(16f, 16f)
                lineTo(17.5f, 12f); lineTo(21f, 12f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("LabLock") {
            strokePath { moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 19.5f); lineTo(6f, 19.5f); close() }
            strokePath { moveTo(8.5f, 11f); lineTo(8.5f, 8f); curveTo(8.5f, 5f, 15.5f, 5f, 15.5f, 8f); lineTo(15.5f, 11f) }
        }
    }

    val Unlock: ImageVector by lazy {
        icon("LabUnlock") {
            strokePath { moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 19.5f); lineTo(6f, 19.5f); close() }
            strokePath { moveTo(8.5f, 11f); lineTo(8.5f, 8f); curveTo(8.5f, 5f, 15.5f, 5f, 15.5f, 7f) }
        }
    }

    val Reset: ImageVector by lazy {
        icon("LabReset") {
            strokePath {
                moveTo(6f, 9f); lineTo(6f, 4.5f); lineTo(10.5f, 4.5f)
            }
            strokePath {
                moveTo(6.5f, 8.8f)
                curveTo(8.2f, 5.8f, 12f, 4.5f, 15.4f, 5.8f)
                curveTo(19f, 7.2f, 20.4f, 11.4f, 18.8f, 15f)
                curveTo(17.2f, 18.5f, 13f, 20f, 9.4f, 18.4f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("LabClose") {
            strokePath { moveTo(6f, 6f); lineTo(18f, 18f) }
            strokePath { moveTo(18f, 6f); lineTo(6f, 18f) }
        }
    }

    val AlignH: ImageVector by lazy {
        icon("LabAlignH") {
            strokePath(1.6f) { moveTo(3f, 12f); lineTo(21f, 12f) }
            strokePath { moveTo(6f, 8f); lineTo(10f, 8f); lineTo(10f, 16f); lineTo(6f, 16f); close() }
            strokePath { moveTo(14f, 9.5f); lineTo(18f, 9.5f); lineTo(18f, 14.5f); lineTo(14f, 14.5f); close() }
        }
    }

    val AlignV: ImageVector by lazy {
        icon("LabAlignV") {
            strokePath(1.6f) { moveTo(12f, 3f); lineTo(12f, 21f) }
            strokePath { moveTo(8f, 6f); lineTo(16f, 6f); lineTo(16f, 10f); lineTo(8f, 10f); close() }
            strokePath { moveTo(9.5f, 14f); lineTo(14.5f, 14f); lineTo(14.5f, 18f); lineTo(9.5f, 18f); close() }
        }
    }

    val ColorDot: ImageVector by lazy {
        icon("LabColor") {
            strokePath {
                moveTo(12f, 4f)
                curveTo(16.4f, 4f, 20f, 7.6f, 20f, 12f)
                curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(7.6f, 20f, 4f, 16.4f, 4f, 12f)
                curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
            }
            strokePath {
                moveTo(12f, 8f); lineTo(12f, 16f)
                moveTo(8f, 12f); lineTo(16f, 12f)
            }
        }
    }

    val Save: ImageVector by lazy {
        icon("LabSave") {
            strokePath { moveTo(5f, 4.5f); lineTo(17f, 4.5f); lineTo(19.5f, 7f); lineTo(19.5f, 19.5f); lineTo(5f, 19.5f); close() }
            strokePath { moveTo(8f, 4.5f); lineTo(8f, 9f); lineTo(15f, 9f); lineTo(15f, 4.5f) }
            strokePath { moveTo(8f, 19.5f); lineTo(8f, 13.5f); lineTo(16f, 13.5f); lineTo(16f, 19.5f) }
        }
    }

    val Folder: ImageVector by lazy {
        icon("LabFolder") {
            strokePath { moveTo(4f, 7f); lineTo(9.5f, 7f); lineTo(11.5f, 9f); lineTo(20f, 9f); lineTo(20f, 18.5f); lineTo(4f, 18.5f); close() }
        }
    }

    val Settings: ImageVector by lazy {
        icon("LabSettings") {
            strokePath {
                moveTo(12f, 8.5f)
                curveTo(14f, 8.5f, 15.5f, 10f, 15.5f, 12f)
                curveTo(15.5f, 14f, 14f, 15.5f, 12f, 15.5f)
                curveTo(10f, 15.5f, 8.5f, 14f, 8.5f, 12f)
                curveTo(8.5f, 10f, 10f, 8.5f, 12f, 8.5f)
            }
            strokePath {
                moveTo(12f, 4f); lineTo(12f, 6.2f)
                moveTo(12f, 17.8f); lineTo(12f, 20f)
                moveTo(4f, 12f); lineTo(6.2f, 12f)
                moveTo(17.8f, 12f); lineTo(20f, 12f)
                moveTo(6.3f, 6.3f); lineTo(7.9f, 7.9f)
                moveTo(16.1f, 16.1f); lineTo(17.7f, 17.7f)
                moveTo(17.7f, 6.3f); lineTo(16.1f, 7.9f)
                moveTo(7.9f, 16.1f); lineTo(6.3f, 17.7f)
            }
        }
    }

    val Flask: ImageVector by lazy {
        icon("LabFlask") {
            strokePath {
                moveTo(9f, 4.5f); lineTo(15f, 4.5f)
                moveTo(10f, 4.5f); lineTo(10f, 10f); lineTo(5f, 19f)
                lineTo(19f, 19f); lineTo(14f, 10f); lineTo(14f, 4.5f)
            }
            strokePath(1.6f) { moveTo(7.5f, 15f); lineTo(16.5f, 15f) }
        }
    }

    val Check: ImageVector by lazy {
        icon("LabCheck") {
            strokePath { moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f) }
        }
    }

    fun categoryIcon(cat: PartCategory): ImageVector = when (cat) {
        PartCategory.BASIC -> Wire
        PartCategory.SOURCES -> icon("CatSrc") {
            strokePath {
                moveTo(12f, 5f); curveTo(16f, 5f, 19f, 8f, 19f, 12f)
                curveTo(19f, 16f, 16f, 19f, 12f, 19f)
                curveTo(8f, 19f, 5f, 16f, 5f, 12f)
                curveTo(5f, 8f, 8f, 5f, 12f, 5f)
            }
            strokePath(1.6f) { moveTo(12f, 8f); lineTo(12f, 12f); moveTo(10f, 10f); lineTo(14f, 10f) }
            strokePath(1.6f) { moveTo(10f, 15f); lineTo(14f, 15f) }
        }
        PartCategory.PASSIVE -> Schematic
        PartCategory.SWITCHES -> icon("CatSw") {
            strokePath { moveTo(4f, 14f); lineTo(8f, 14f); lineTo(15f, 8f) }
            strokePath { moveTo(16f, 14f); lineTo(20f, 14f) }
        }
        PartCategory.DIODES -> icon("CatDiode") {
            strokePath { moveTo(4f, 12f); lineTo(9f, 12f); moveTo(15f, 12f); lineTo(20f, 12f) }
            strokePath { moveTo(9f, 7f); lineTo(15f, 12f); lineTo(9f, 17f); close() }
            strokePath { moveTo(15f, 7f); lineTo(15f, 17f) }
        }
        PartCategory.TRANSISTORS -> icon("CatBjt") {
            strokePath { moveTo(4f, 12f); lineTo(9f, 12f); moveTo(9f, 7f); lineTo(9f, 17f) }
            strokePath { moveTo(9f, 10f); lineTo(16f, 6f); lineTo(16f, 4f) }
            strokePath { moveTo(9f, 14f); lineTo(16f, 18f); lineTo(16f, 20f) }
        }
        PartCategory.ANALOG -> Scope
        PartCategory.DIGITAL -> icon("CatDig") {
            strokePath {
                moveTo(4f, 16f); lineTo(7f, 16f); lineTo(7f, 8f)
                lineTo(12f, 8f); lineTo(12f, 16f); lineTo(16f, 16f)
                lineTo(16f, 8f); lineTo(20f, 8f)
            }
        }
        PartCategory.ICS -> Cube3D
        PartCategory.METERS -> icon("CatMeter") {
            strokePath {
                moveTo(12f, 5f); curveTo(16f, 5f, 19f, 8f, 19f, 12f)
                curveTo(19f, 16f, 16f, 19f, 12f, 19f)
                curveTo(8f, 19f, 5f, 16f, 5f, 12f)
                curveTo(5f, 8f, 8f, 5f, 12f, 5f)
            }
            strokePath(1.8f) { moveTo(12f, 14f); lineTo(15.5f, 9f) }
        }
        PartCategory.SPECIAL -> Flask
    }
}
