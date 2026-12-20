package com.swipeclean.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.swipeclean.app.data.Permissions
import com.swipeclean.app.ui.nav.SwipeCleanNav
import com.swipeclean.app.ui.onboarding.PermissionScreen
import com.swipeclean.app.ui.theme.SwipeCleanTheme

class MainActivity : ComponentActivity() {
    private val container: AppContainer
        get() = (application as SwipeCleanApp).container

    private val refreshTrigger = mutableIntStateOf(0)

    private val mediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshTrigger.value += 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            SwipeCleanTheme {
                val lifecycleOwner = LocalLifecycleOwner.current
                val tick by refreshTrigger
                var permissionState by remember { mutableStateOf(Permissions.check(this)) }

                DisposableEffect(lifecycleOwner, tick) {
                    val update = {
                        val next = Permissions.check(this@MainActivity)
                        permissionState = next
                        if (next.hasAllFilesAccess) {
                            container.syncManager.start()
                        } else {
                            container.syncManager.stop()
                        }
                    }
                    update()

                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            update()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                if (!permissionState.hasAllFilesAccess) {
                    PermissionScreen(
                        onOpenSettings = {
                            startActivity(Permissions.allFilesSettingsIntent(this))
                        },
                    )
                } else {
                    SwipeCleanNav(
                        container = container,
                        hasPartialVisualAccess = permissionState.hasPartialVisualAccess,
                        onAllowFullAccess = {
                            // Open app details settings so the user can pick "Allow all" for media.
                            if (Permissions.isPartialVisualAccess(this)) {
                                startActivity(Permissions.appDetailsSettingsIntent(this))
                            } else {
                                mediaPermissionLauncher.launch(Permissions.runtimeMediaPermissions())
                            }
                        },
                    )
                }
            }
        }
    }
}
