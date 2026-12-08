package app.bazilo

import androidx.compose.ui.window.ComposeUIViewController

@Suppress("FunctionName", "unused") // Called from Swift (ContentView.swift).
fun MainViewController() = ComposeUIViewController { App(IosAppContainer.instance) }
