package com.delwin.conqr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.delwin.conqr.ui.screens.MainScreen
import com.delwin.conqr.ui.theme.CONQRTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { 
            CONQRTheme { 
                MainScreen() 
            } 
        }
    }
}
