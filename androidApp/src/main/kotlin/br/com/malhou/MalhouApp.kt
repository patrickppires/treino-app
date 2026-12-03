package br.com.malhou

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import br.com.malhou.content.ContentLoad
import br.com.malhou.content.ContentLoader
import br.com.malhou.content.ContentSets
import br.com.malhou.data.MalhouDatabase
import br.com.malhou.data.MalhouRepository
import br.com.malhou.domain.ContentSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.Locale

class MalhouApp : Application() {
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
            MalhouRepository(
                db = MalhouDatabase.create(this),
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
    val repository: MalhouRepository,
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
