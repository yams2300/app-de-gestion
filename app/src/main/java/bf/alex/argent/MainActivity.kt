package bf.alex.argent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import bf.alex.argent.ui.ArgentViewModel
import bf.alex.argent.ui.NavigationMonArgent
import bf.alex.argent.ui.Teintes
import bf.alex.argent.ui.ThemeMonArgent

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val depot = (application as ArgentApp).depot

        setContent {
            ThemeMonArgent {
                val vm: ArgentViewModel = viewModel(factory = ArgentViewModel.fabrique(depot))
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxSize().background(Teintes.Fond),
                    color = Teintes.Fond
                ) {
                    NavigationMonArgent(vm)
                }
            }
        }
    }
}
