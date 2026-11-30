// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.auth.ui.login

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class ServerUrlInputTest {

  @Test
  fun `a space typed mid-url is dropped and the cursor stays put`() {
    // The user typed a space after "abs." — the cursor sits just past it
    val typed = TextFieldValue("https://abs. example.com", TextRange(13))

    assertThat(typed.withoutWhitespace())
      .isEqualTo(TextFieldValue("https://abs.example.com", TextRange(12)))
  }

  @Test
  fun `pasted whitespace is dropped around a selection`() {
    val pasted = TextFieldValue(" https://abs.example.com \n", TextRange(1, 24))

    assertThat(pasted.withoutWhitespace())
      .isEqualTo(TextFieldValue("https://abs.example.com", TextRange(0, 23)))
  }

  @Test
  fun `a url without whitespace is left alone`() {
    val value = TextFieldValue("https://abs.example.com", TextRange(5))

    assertThat(value.withoutWhitespace()).isEqualTo(value)
  }
}
