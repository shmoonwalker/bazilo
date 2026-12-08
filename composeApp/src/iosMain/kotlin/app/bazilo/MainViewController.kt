package app.bazilo

import androidx.compose.ui.window.ComposeUIViewController
import app.bazilo.data.BaziloStores

private val container by lazy { AppContainer(BaziloStores()) }

@Suppress("FunctionName", "unused") // Called from Swift (ContentView.swift).
fun MainViewController() = ComposeUIViewController { App(container) }
