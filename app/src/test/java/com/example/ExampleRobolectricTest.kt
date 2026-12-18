package com.example

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.ui.viewmodel.RelationshipViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowLooper
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Before
  fun setUp() {
    // Controle determinístico do Choreographer no Robolectric:
    // pausa o avanço automático infinito de frames para que animações contínuas de
    // Compose (rememberInfiniteTransition em GameHomeScreen/VDAnimations) sejam
    // executadas apenas sob avanço finito e controlado do relógio nos testes.
    ShadowChoreographer.setPaused(true)
    ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
  }

  @After
  fun tearDown() {
    ShadowChoreographer.reset()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Verdade ou Desafio", appName)
  }

  @Test
  fun `launch main activity and verify no crash`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java)
    try {
      val activity = controller.create().start().resume().get()
      ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(16))
      assertNotNull(activity)
      assertNotNull(activity.findViewById<android.view.View>(android.R.id.content))
    } finally {
      controller.pause().stop().destroy()
    }
  }

  @Test
  fun `verify navigation to all screens does not crash`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java)
    try {
      val activity = controller.create().start().resume().get()
      ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(16))

      val decorator = activity.findViewById<android.view.View>(android.R.id.content)
      assertNotNull(decorator)

      val vm = ViewModelProvider(activity)[RelationshipViewModel::class.java]
      val routes = listOf("HOME", "BIBLIOTECA", "PROFILE", "PREVIEW", "LOBBY", "LOADING", "SUMMARY", "HOME")
      routes.forEach { route ->
        vm.navigateTo(route)
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(16))
        assertEquals(route, vm.currentScreen.value)
      }
    } finally {
      controller.pause().stop().destroy()
    }
  }
}
