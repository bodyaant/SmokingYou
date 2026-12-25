package com.smokingtracker.ui.achievements.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.MedalCardQrModule
import com.smokingtracker.ui.theme.MedalCardQrQuietZone
import com.smokingtracker.ui.theme.Spacing

const val SMOKING_YOU_GITHUB_URL = "https://github.com/bodyaant/SmokingYou"
const val SMOKING_YOU_REPO_SLUG = "bodyaant/SmokingYou"

/**
 * Precomputed ISO/IEC 18004 QR Code Version 3-M (29×29, mask 2, BCH format 0x5E7C)
 * encoding [SMOKING_YOU_GITHUB_URL] in byte mode with 26 Reed-Solomon ECC codewords.
 */
internal val GITHUB_QR_MATRIX: List<String> = listOf(
    "#######..#.###..##.##.#######",
    "#.....#..#.######.#...#.....#",
    "#.###.#.#..#..##....#.#.###.#",
    "#.###.#.##..###.##....#.###.#",
    "#.###.#.#.###.###.###.#.###.#",
    "#.....#.#.##..###.#.#.#.....#",
    "#######.#.#.#.#.#.#.#.#######",
    "........##..#.#.#..##........",
    "#.#####..##....#.#.#..#####..",
    "#.####...#..##..#.###.###...#",
    "##..#.##...#####..#.....#....",
    "..#..#.......#..#..#.....#.#.",
    "##....#.#...#.#..#.......##..",
    "..#.#..###.#....#########...#",
    "##...###..###..###..##..###..",
    "..#.##.##..##.##..#######..#.",
    "##.####.##..#....#.#.#.#.##..",
    "###.#..#.....##.#..#.####.#.#",
    "#...#.###.#..####...#.###.#..",
    "#..##...####.#....#.###....#.",
    "#.##.##...##..#..########.###",
    "........###.....###.#...#####",
    "#######..###...###.##.#.###..",
    "#.....#.##.#..#.#..##...#..##",
    "#.###.#.##..#.......#####.#..",
    "#.###.#.#.#####.#..##....####",
    "#.###.#.#####..#############.",
    "#.....#...#.#####...##.#.#.#.",
    "#######.#######..#.#..###.#..",
)

private fun isInsideFinderPattern(row: Int, col: Int, size: Int): Boolean {
    val inTop = row in 0..6
    val inBottom = row in (size - 7) until size
    val inLeft = col in 0..6
    val inRight = col in (size - 7) until size
    return (inTop && inLeft) || (inTop && inRight) || (inBottom && inLeft)
}

@Composable
fun SmokingYouQrBadge(
    qrSize: Dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MedalCardQrQuietZone,
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .padding(Spacing.sm)
                .size(qrSize),
        ) {
            val matrix = GITHUB_QR_MATRIX
            val count = matrix.size
            val module = size.width / count.toFloat()

            // Rounded M3E finder patterns at top-left, top-right, and bottom-left.
            val finderOrigins = listOf(
                0 to 0,
                0 to (count - 7),
                (count - 7) to 0,
            )
            for ((originRow, originCol) in finderOrigins) {
                val left = originCol * module
                val top = originRow * module
                drawRoundRect(
                    color = MedalCardQrModule,
                    topLeft = Offset(left, top),
                    size = Size(module * 7f, module * 7f),
                    cornerRadius = CornerRadius(module * 1.4f, module * 1.4f),
                )
                drawRoundRect(
                    color = MedalCardQrQuietZone,
                    topLeft = Offset(left + module, top + module),
                    size = Size(module * 5f, module * 5f),
                    cornerRadius = CornerRadius(module * 0.9f, module * 0.9f),
                )
                drawRoundRect(
                    color = MedalCardQrModule,
                    topLeft = Offset(left + module * 2f, top + module * 2f),
                    size = Size(module * 3f, module * 3f),
                    cornerRadius = CornerRadius(module * 0.65f, module * 0.65f),
                )
            }

            // Remaining data, timing, alignment, and format modules.
            val moduleCorner = CornerRadius(module * 0.25f, module * 0.25f)
            val overlap = module * 0.02f
            val moduleRectSize = Size(module + overlap, module + overlap)
            for (row in 0 until count) {
                val line = matrix[row]
                for (col in 0 until count) {
                    if (isInsideFinderPattern(row, col, count)) continue
                    if (line[col] == '#') {
                        drawRoundRect(
                            color = MedalCardQrModule,
                            topLeft = Offset(col * module - overlap / 2f, row * module - overlap / 2f),
                            size = moduleRectSize,
                            cornerRadius = moduleCorner,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun SmokingYouQrBadgePreview() {
    AppTheme {
        SmokingYouQrBadge(qrSize = 96.dp, modifier = Modifier.padding(Spacing.lg))
    }
}
