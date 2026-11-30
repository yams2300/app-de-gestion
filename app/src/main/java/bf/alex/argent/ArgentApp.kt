package bf.alex.argent

import android.app.Application
import bf.alex.argent.data.ArgentDatabase
import bf.alex.argent.data.Depot

class ArgentApp : Application() {

    val depot: Depot by lazy { Depot(ArgentDatabase.obtenir(this)) }
}
