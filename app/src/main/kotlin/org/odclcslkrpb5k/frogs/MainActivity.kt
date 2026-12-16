package org.odclcslkrpb5k.frogs

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowInsets
import android.view.WindowInsetsController
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.random.Random
import org.odclcslkrpb5k.frogs.adapters.BestStore
import org.odclcslkrpb5k.frogs.core.FrogModel
import org.odclcslkrpb5k.frogs.core.Outcome
import org.odclcslkrpb5k.frogs.core.Saved
import org.odclcslkrpb5k.frogs.core.Session

/**
 * The game, full screen. Each launch begins at the setup screen. The best score and the hints
 * learned are read on the disk thread before play begins, and saved there after each game and when
 * the game leaves the screen.
 */
class MainActivity : Activity() {
    private val view by lazy { GameView(this) }
    private val store by lazy { BestStore(filesDir) }
    private var loaded = false
    private var saved = Saved()

    /**
     * The games. Fixed swamps and weather only for a launch with the seed extra (adb: the emulator
     * scenarios); the launcher never sets it, so every game she plays is new.
     */
    private val session by lazy {
        Session(if (intent.hasExtra(SEED)) intent.getLongExtra(SEED, 0) else Random.nextLong())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(view)
        view.session = session
        view.onEnded = { save() }
        // The frogs' models of cubes, made before play rather than at a first leap (a stutter).
        disk.execute { check(FrogModel.warm() > 0) }
        disk.execute {
            val loadedSaved = store.load()
            main.post {
                if (!isDestroyed) {
                    saved = loadedSaved
                    view.best = maxOf(view.best, loadedSaved.best)
                    view.bestBefore = loadedSaved.best
                    loadedSaved.learned.forEachIndexed { h, n ->
                        if (h < session.learned.size) session.learned[h] = n
                    }
                    loaded = true
                    if (hasWindowFocus()) view.resume()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (loaded) view.resume()
    }

    override fun onPause() {
        super.onPause()
        view.pause()
        save()
    }

    override fun onDestroy() {
        super.onDestroy()
        view.release()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        window.insetsController?.let {
            it.hide(WindowInsets.Type.systemBars())
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        if (loaded) view.resume()
    }

    /** A higher best score, or hints learned, are written to the disk. */
    private fun save() {
        val now = Saved(maxOf(view.best, saved.best), session.learned.toList())
        if (!loaded || now == saved) return
        saved = now
        disk.execute {
            val done = store.save(now)
            if (done is Outcome.Err) Log.w(TAG, "best not saved: ${done.error}")
        }
    }

    private companion object {
        const val TAG = "MainActivity"
        const val SEED = "seed"

        /** The one thread that reads and writes the best score, in the order asked. */
        val disk: ExecutorService = Executors.newSingleThreadExecutor()
        val main = Handler(Looper.getMainLooper())
    }
}
