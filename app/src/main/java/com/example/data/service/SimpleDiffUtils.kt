package com.example.data.service

enum class DiffType {
    ADDED, REMOVED, UNCHANGED
}

data class DiffLine(
    val text: String,
    val type: DiffType
)

object SimpleDiffUtils {
    fun generateDiff(oldText: String, newText: String): List<DiffLine> {
        val oldLines = oldText.split("\n")
        val newLines = newText.split("\n")
        val diff = mutableListOf<DiffLine>()

        var i = 0
        var j = 0
        while (i < oldLines.size && j < newLines.size) {
            if (oldLines[i] == newLines[j]) {
                diff.add(DiffLine(oldLines[i], DiffType.UNCHANGED))
                i++
                j++
            } else {
                // Look ahead to find matches
                val nextMatchInNew = newLines.drop(j).indexOf(oldLines[i])
                val nextMatchInOld = oldLines.drop(i).indexOf(newLines[j])

                if (nextMatchInNew != -1 && (nextMatchInOld == -1 || nextMatchInNew <= nextMatchInOld)) {
                    for (k in j until (j + nextMatchInNew)) {
                        diff.add(DiffLine(newLines[k], DiffType.ADDED))
                    }
                    j += nextMatchInNew
                } else if (nextMatchInOld != -1) {
                    for (k in i until (i + nextMatchInOld)) {
                        diff.add(DiffLine(oldLines[k], DiffType.REMOVED))
                    }
                    i += nextMatchInOld
                } else {
                    diff.add(DiffLine(oldLines[i], DiffType.REMOVED))
                    diff.add(DiffLine(newLines[j], DiffType.ADDED))
                    i++
                    j++
                }
            }
        }

        while (i < oldLines.size) {
            diff.add(DiffLine(oldLines[i], DiffType.REMOVED))
            i++
        }
        while (j < newLines.size) {
            diff.add(DiffLine(newLines[j], DiffType.ADDED))
            j++
        }

        return diff
    }
}
