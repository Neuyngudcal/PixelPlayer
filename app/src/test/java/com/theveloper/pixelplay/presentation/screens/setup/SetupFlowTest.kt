package com.theveloper.pixelplay.presentation.screens.setup

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.presentation.viewmodel.SetupUiState
import org.junit.jupiter.api.Test

class SetupFlowTest {

    @Test
    fun `pages lead from welcome to finish and back`() {
        assertThat(generateSequence(SetupPage.WELCOME) { it.next }.toList())
            .containsExactlyElementsIn(SetupPage.entries).inOrder()
        assertThat(generateSequence(SetupPage.FINISH) { it.previous }.toList())
            .containsExactlyElementsIn(SetupPage.entries.reversed()).inOrder()
    }

    @Test
    fun `older Android versions are not asked for permissions they do not have`() {
        assertThat(setupPermissions(30))
            .containsExactly(SetupPermission.MEDIA, SetupPermission.BACKGROUND).inOrder()
        assertThat(setupPermissions(32))
            .containsExactly(SetupPermission.MEDIA, SetupPermission.EXACT_ALARMS, SetupPermission.BACKGROUND)
            .inOrder()
        assertThat(setupPermissions(33)).containsExactlyElementsIn(SetupPermission.entries).inOrder()
    }

    @Test
    fun `required permissions are asked for one after the other`() {
        val permissions = setupPermissions(36)
        val none = SetupUiState()
        val media = none.copy(mediaPermissionGranted = true)
        val both = media.copy(notificationsPermissionGranted = true)

        assertThat(none.missingRequiredPermission(permissions)).isEqualTo(SetupPermission.MEDIA)
        assertThat(media.missingRequiredPermission(permissions)).isEqualTo(SetupPermission.NOTIFICATIONS)
        assertThat(both.missingRequiredPermission(permissions)).isNull()
    }

    @Test
    fun `optional permissions never keep the user from going on`() {
        val state = SetupUiState(mediaPermissionGranted = true, notificationsPermissionGranted = true)

        assertThat(state.isGranted(SetupPermission.EXACT_ALARMS)).isFalse()
        assertThat(state.isGranted(SetupPermission.BACKGROUND)).isFalse()
        assertThat(state.missingRequiredPermission(setupPermissions(36))).isNull()
    }
}
