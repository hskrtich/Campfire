// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.auth.ui.login.composables

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.v2.runComposeUiTest
import app.campfire.auth.ui.login.AuthMethodState
import app.campfire.auth.ui.login.ConnectionState
import app.campfire.auth.ui.login.OpenIdUiState
import app.campfire.ui.theming.api.AppTheme
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.slack.circuit.sharedelements.PreviewSharedElementTransitionLayout
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, ExperimentalSharedTransitionApi::class)
class ServerCardFocusTest {

  // The password field only appears once the server is found, like after picking an account
  private var connectionState by mutableStateOf<ConnectionState>(ConnectionState.Loading)
  private var checkServerRequests = 0
  private var serverUrl by mutableStateOf("https://abs.example.com")

  // Plays the presenter's part: a check asked for with enter lasts until the address changes
  private var serverCheckRequested by mutableStateOf(false)

  @Test
  fun `the password field takes focus when it appears if asked to`() = runComposeUiTest {
    setContent { Card(focusPassword = true) }
    connectionState = FOUND

    onNodeWithText("Password").assertIsFocused()
  }

  @Test
  fun `the password field doesn't take focus otherwise`() = runComposeUiTest {
    setContent { Card(focusPassword = false) }
    connectionState = FOUND

    onNodeWithText("Password").assertIsNotFocused()
  }

  @Test
  fun `enter in the server address checks the server and keeps focus there`() = runComposeUiTest {
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()

    onNodeWithText("Server address").performImeAction()

    onNodeWithText("Server address").assertIsFocused()
    assertThat(checkServerRequests).isEqualTo(1)
  }

  @Test
  fun `enter in the server address moves on to the username once the server is found`() = runComposeUiTest {
    connectionState = FOUND
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()

    onNodeWithText("Server address").performImeAction()

    onNodeWithText("Username").assertIsFocused()
    assertThat(checkServerRequests).isEqualTo(0)
  }

  @Test
  fun `finding the server after enter leaves the cursor in the server address`() = runComposeUiTest {
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()
    onNodeWithText("Server address").performImeAction()

    connectionState = FOUND

    onNodeWithText("Server address").assertIsFocused()
  }

  @Test
  fun `changing the server address after enter goes back to moving on to the username`() = runComposeUiTest {
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()
    onNodeWithText("Server address").performImeAction()

    // Like tapping a port or domain snippet above the keyboard
    serverUrl = "https://abs.example.com:13378"
    serverCheckRequested = false
    connectionState = FOUND

    onNodeWithText("Username").assertIsFocused()
  }

  @Test
  fun `finding the server while typing moves on to the username`() = runComposeUiTest {
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()

    connectionState = FOUND

    onNodeWithText("Username").assertIsFocused()
  }

  @Test
  fun `finding a server without password login leaves the cursor in the server address`() = runComposeUiTest {
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()

    connectionState = OPENID_ONLY

    onNodeWithText("Server address").assertIsFocused()
  }

  @Test
  fun `enter on a server without password login leaves the cursor in the server address`() = runComposeUiTest {
    connectionState = OPENID_ONLY
    setContent { Card(focusPassword = false) }
    onNodeWithText("Server address").performClick()

    onNodeWithText("Server address").performImeAction()

    onNodeWithText("Server address").assertIsFocused()
  }

  @Composable
  private fun Card(focusPassword: Boolean) = PreviewSharedElementTransitionLayout {
    ServerCard(
      theme = AppTheme.Fixed.Tent,
      onThemeChange = {},
      serverName = "Home",
      onServerNameChange = {},
      serverUrl = serverUrl,
      onServerUrlChange = {},
      onCheckServer = {
        checkServerRequests++
        serverCheckRequested = true
      },
      serverCheckRequested = serverCheckRequested,
      urlState = rememberServerUrlFieldState(serverUrl),
      networkSettings = null,
      onEditNetworkSettingsClick = {},
      onServiceTokenClick = {},
      username = "alice",
      onUsernameChange = {},
      password = "",
      onPasswordChange = {},
      onGo = {},
      connectionState = connectionState,
      authError = null,
      isAuthenticating = false,
      focusPassword = focusPassword,
    )
  }

  private companion object {
    val FOUND = ConnectionState.Success(
      AuthMethodState(passwordAuthEnabled = true, openIdState = null),
    )
    val OPENID_ONLY = ConnectionState.Success(
      AuthMethodState(
        passwordAuthEnabled = false,
        openIdState = OpenIdUiState(customMessage = null, buttonText = null),
      ),
    )
  }
}
