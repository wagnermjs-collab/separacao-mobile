package br.com.mundoembalagens.entregas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sb.init(applicationContext)
        setContent {
            AppTheme {
                App(viewModel())
            }
        }
    }
}
