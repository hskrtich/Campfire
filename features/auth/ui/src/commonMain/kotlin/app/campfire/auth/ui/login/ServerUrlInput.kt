// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.auth.ui.login

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Whitespace is never valid in a server url, so it is dropped as it's typed or pasted. */
internal fun String.withoutWhitespace(): String = filterNot(Char::isWhitespace)

/** Drops whitespace from the field, keeping the cursor where it was relative to the remaining text. */
internal fun TextFieldValue.withoutWhitespace(): TextFieldValue {
  if (text.none(Char::isWhitespace)) return this
  fun keptBefore(offset: Int) = text.take(offset).withoutWhitespace().length
  return copy(
    text = text.withoutWhitespace(),
    selection = TextRange(keptBefore(selection.start), keptBefore(selection.end)),
    composition = null,
  )
}
