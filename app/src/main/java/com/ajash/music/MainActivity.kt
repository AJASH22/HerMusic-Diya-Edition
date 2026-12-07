package com.ajash.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ajash.music.ui.screens.HerMusicRoot
import com.ajash.music.ui.theme.HerMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HerMusicTheme {
                HerMusicRoot()
            }
        }
    }
}
