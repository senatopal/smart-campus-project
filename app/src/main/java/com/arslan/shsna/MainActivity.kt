package com.arslan.shsna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arslan.shsna.ui.LoginScreen
import com.arslan.shsna.ui.RegisterScreen
import com.arslan.shsna.ui.theme.SHSNATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SHSNATheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                   // LoginScreen()
                    RegisterScreen()
                }
            }
        }
    }
}
