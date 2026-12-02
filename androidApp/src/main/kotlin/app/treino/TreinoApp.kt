package app.treino

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import app.treino.content.ContentLoad
import app.treino.content.ContentLoader
import app.treino.content.ContentSets
import app.treino.data.TreinoDatabase
import app.treino.data.TreinoRepository
import app.treino.domain.ContentSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.Locale

class TreinoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleFix.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        val json = assets.open(ContentSets.BUNDLED_PATH).bufferedReader().use { it.readText() }
        val loaded = ContentLoader.load(json)
        check(loaded is ContentLoad.Ok) {
            (loaded as ContentLoad.Failed).errors.joinToString("\n")
        }
        val repository =
            TreinoRepository(
                db = TreinoDatabase.create(this),
                content = loaded.content,
            )
        container = AppContainer(content = loaded.content, repository = repository)
        runBlocking(Dispatchers.IO) {
            repository.ensureSeeded(getString(R.string.gym_name))
        }
    }
}

class AppContainer(
    val content: ContentSet,
    val repository: TreinoRepository,
)

object LocaleFix {
    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag("pt-BR")
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
